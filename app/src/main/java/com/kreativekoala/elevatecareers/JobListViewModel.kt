package com.kreativekoala.elevatecareers

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kreativekoala.elevatecareers.data.JobPreferences
import com.kreativekoala.elevatecareers.data.ProfileDataManager
import io.github.jan.supabase.SupabaseClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job as CoroutineJob

data class JobListUiState(
    val jobs: List<Job> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val searchQuery: String = "",
    val isRemoteOnly: Boolean = false,
    val selectedEmploymentType: String? = null,
    val userPreferences: JobPreferences? = null,
    val isPersonalized: Boolean = false,
    val nextOffset: Int = 0,
    val hasMore: Boolean = false,
    val isLoadingMore: Boolean = false
) {
    /** All user-facing filters reset: no search text, Remote off, no job type. */
    fun withFiltersCleared(): JobListUiState =
        copy(searchQuery = "", isRemoteOnly = false, selectedEmploymentType = null)
}

/** Pure paging helpers, kept outside the ViewModel so they can be unit-tested. */
object JobPaging {
    const val PAGE_SIZE = 50

    /** A full page means the server may have more; a short page is the last one. */
    fun hasMore(pageSize: Int, limit: Int = PAGE_SIZE): Boolean = pageSize >= limit

    /** Appends [page] to [existing], skipping jobs whose id is already listed. */
    fun append(existing: List<Job>, page: List<Job>): List<Job> {
        val seen = existing.mapTo(HashSet()) { it.id }
        return existing + page.filter { seen.add(it.id) }
    }
}

/**
 * How many of [job]'s skills (case-insensitive, de-duplicated) appear in the user's saved skills,
 * as (matched, total). Null when either list is empty or nothing matches, so no line is shown.
 */
fun skillsMatch(job: Job, prefs: JobPreferences?): Pair<Int, Int>? {
    val userSkills = prefs?.skills.orEmpty().mapNotNullTo(HashSet()) { s -> s.trim().lowercase().ifEmpty { null } }
    val jobSkills = job.skills.mapNotNull { s -> s.trim().lowercase().ifEmpty { null } }.distinct()
    if (userSkills.isEmpty() || jobSkills.isEmpty()) return null
    val matched = jobSkills.count { it in userSkills }
    return if (matched == 0) null else matched to jobSkills.size
}

class JobListViewModel(
    private val supabaseClient: SupabaseClient
) : ViewModel() {

    private val apiService = ApiService()
    private val profileDataManager = ProfileDataManager.getInstance(supabaseClient)

    private val _uiState = MutableStateFlow(JobListUiState())
    val uiState: StateFlow<JobListUiState> = _uiState.asStateFlow()

    // Bumped by every first-page load so stale responses are discarded.
    private var requestGeneration = 0
    private var loadedFilters = JobListUiState()
    private var loadJob: CoroutineJob? = null
    private val searchDebouncer = SearchDebouncer(viewModelScope) { loadJobs() }

    companion object {
        private const val TAG = "JobListViewModel"
    }

    init {
        loadUserPreferences()
        loadJobs()
    }

    /**
     * Load user preferences for personalized filtering
     */
    private fun loadUserPreferences() {
        viewModelScope.launch {
            val result = profileDataManager.getUserPreferences()

            result.fold(
                onSuccess = { prefs ->
                    _uiState.update {
                        it.copy(
                            userPreferences = prefs,
                            isPersonalized = true
                        )
                    }
                    Log.d(TAG, "✅ User preferences loaded")

                    // Reload jobs with preferences
                    loadJobs()
                },
                onFailure = { error ->
                    Log.w(TAG, "Could not load preferences: ${error.message}")
                    // Continue without personalization
                }
            )
        }
    }

    /**
     * Load jobs with optional personalization
     */
    fun loadJobs() {
        // A new first-page request invalidates any in-flight request (including loadMore).
        val generation = ++requestGeneration
        val filters = _uiState.value
        loadedFilters = filters
        // Drop any in-flight load so an older (slower) response can't overwrite newer results.
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isLoadingMore = false, error = null) }

            val result = fetchPage(filters, offset = 0)
            if (generation != requestGeneration) return@launch

            result.fold(
                onSuccess = { jobs ->
                    // Apply personalization if available
                    val personalizedJobs = if (_uiState.value.isPersonalized) {
                        applyPersonalization(jobs)
                    } else {
                        jobs
                    }

                    _uiState.update {
                        it.copy(
                            jobs = JobPaging.append(emptyList(), personalizedJobs),
                            isLoading = false,
                            error = null,
                            nextOffset = jobs.size,
                            hasMore = JobPaging.hasMore(jobs.size)
                        )
                    }
                    Log.d(TAG, "✅ Loaded ${personalizedJobs.size} jobs")
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: "Failed to load jobs"
                        )
                    }
                    Log.e(TAG, "❌ Failed to load jobs: ${error.message}")
                }
            )
        }
    }

    /**
     * Fetch the next page and append it. Personalized sorting applies within each page only.
     */
    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore || !state.hasMore) return
        val generation = requestGeneration
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }

            // Use the filters the current list was loaded with, not a typed-but-unsubmitted query.
            val result = fetchPage(loadedFilters, offset = state.nextOffset)
            // A filter/search change happened meanwhile: drop this page.
            if (generation != requestGeneration) return@launch

            result.fold(
                onSuccess = { page ->
                    val sorted = if (_uiState.value.isPersonalized) applyPersonalization(page) else page
                    _uiState.update {
                        it.copy(
                            jobs = JobPaging.append(it.jobs, sorted),
                            nextOffset = it.nextOffset + page.size,
                            hasMore = JobPaging.hasMore(page.size),
                            isLoadingMore = false
                        )
                    }
                },
                onFailure = { error ->
                    // Keep the list already shown; the user can scroll again to retry.
                    _uiState.update { it.copy(isLoadingMore = false) }
                    Log.e(TAG, "❌ Failed to load more jobs: ${error.message}")
                }
            )
        }
    }

    private suspend fun fetchPage(state: JobListUiState, offset: Int): Result<List<Job>> {
        return apiService.searchJobs(
            keyword = state.searchQuery.ifBlank { null },
            remote = if (state.isRemoteOnly) true else null,
            employmentType = state.selectedEmploymentType,
            limit = JobPaging.PAGE_SIZE,
            offset = offset
        )
    }

    /**
     * Apply basic personalization filtering to jobs
     */
    private fun applyPersonalization(jobs: List<Job>): List<Job> {
        val prefs = _uiState.value.userPreferences ?: return jobs

        Log.d(TAG, "🎯 Applying personalization: ${prefs.skills.size} skills, ${prefs.desiredRoles.size} roles")

        return jobs
            .map { job -> job to calculateJobScore(job, prefs) }
            .sortedByDescending { it.second } // Sort by score
            .map { it.first }
    }

    /**
     * Calculate basic job match score (0-100)
     */
    private fun calculateJobScore(job: Job, prefs: JobPreferences): Int {
        var score = 50 // Base score

        // Skills match (max +30 points)
        if (prefs.skills.isNotEmpty() && job.skills.isNotEmpty()) {
            val matchingSkills = job.skills.count { jobSkill ->
                prefs.skills.any { prefSkill ->
                    prefSkill.equals(jobSkill, ignoreCase = true)
                }
            }
            val skillScore = (matchingSkills.toFloat() / prefs.skills.size * 30).toInt()
            score += skillScore

            if (matchingSkills > 0) {
                Log.d(TAG, "  ${job.title}: +$skillScore pts (${matchingSkills}/${prefs.skills.size} skills match)")
            }
        }

        // Role match (max +20 points)
        if (prefs.desiredRoles.isNotEmpty()) {
            val roleMatches = prefs.desiredRoles.any { role ->
                job.title.contains(role, ignoreCase = true)
            }
            if (roleMatches) {
                score += 20
                Log.d(TAG, "  ${job.title}: +20 pts (role match)")
            }
        }

        // Remote preference (+10 points)
        if (prefs.remotePreference == "remote_only" && job.remote) {
            score += 10
        } else if (prefs.remotePreference == "onsite" && !job.remote) {
            score += 10
        }

        // Location match (+10 points)
        if (prefs.desiredLocations.isNotEmpty()) {
            val locationMatches = prefs.desiredLocations.any { loc ->
                job.locations.any { jobLoc ->
                    jobLoc.city?.contains(loc, ignoreCase = true) == true ||
                            jobLoc.region?.contains(loc, ignoreCase = true) == true ||
                            jobLoc.country?.contains(loc, ignoreCase = true) == true
                }
            }
            if (locationMatches) {
                score += 10
            }
        }

        // Employment type match (+10 points)
        if (prefs.desiredEmploymentTypes.isNotEmpty() && job.employmentType != null) {
            if (prefs.desiredEmploymentTypes.contains(job.employmentType)) {
                score += 10
            }
        }

        return score.coerceIn(0, 100)
    }

    fun updateSearchQuery(query: String) {
        if (query == _uiState.value.searchQuery) return
        _uiState.update { it.copy(searchQuery = query) }
        // Clearing the box restores the unfiltered list right away; typing is debounced.
        if (query.isBlank()) searchDebouncer.submitNow(query) else searchDebouncer.submit(query)
    }

    /** Run the current search immediately (keyboard Search action). */
    fun submitSearch() {
        searchDebouncer.submitNow(_uiState.value.searchQuery)
    }

    fun search() {
        submitSearch()
    }

    fun toggleRemoteFilter() {
        _uiState.update { it.copy(isRemoteOnly = !it.isRemoteOnly) }
        loadJobs()
    }

    fun selectEmploymentType(type: String?) {
        _uiState.update { it.copy(selectedEmploymentType = type) }
        loadJobs()
    }

    /** Reset search, Remote and job type in one update, then load once. */
    fun clearFilters() {
        _uiState.update { it.withFiltersCleared() }
        loadJobs()
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    override fun onCleared() {
        super.onCleared()
        apiService.close()
    }
}