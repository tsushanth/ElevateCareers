package com.kreativekoala.elevatecareers

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.Duration

@Parcelize
@Serializable
data class Job(
    val id: String,
    val title: String,
    @SerialName("company_name")
    val companyName: String,
    @SerialName("apply_url")
    val applyUrl: String,
    val remote: Boolean = false,
    @SerialName("employment_type")
    val employmentType: String? = null,
    @SerialName("salary_min")
    @Serializable(with = FlexibleIntSerializer::class)
    val salaryMin: Int? = null,
    @SerialName("salary_max")
    @Serializable(with = FlexibleIntSerializer::class)
    val salaryMax: Int? = null,
    @SerialName("salary_currency")
    val salaryCurrency: String? = null,
    @SerialName("posted_at")
    val postedAt: String? = null,
    @SerialName("description_excerpt")
    val descriptionExcerpt: String? = null,
    val locations: List<Location> = emptyList(),
    // The /jobs list returns flat `cities` / `countries` arrays instead of `locations`.
    val cities: List<String>? = null,
    val countries: List<String>? = null,
    val skills: List<String> = emptyList(),
    val promoted: Boolean = false
) : Parcelable

@Parcelize
@Serializable
data class Location(
    val city: String? = null,
    val region: String? = null,
    val country: String? = null
) : Parcelable {
    fun toDisplayString(): String {
        return listOfNotNull(city, region, country)
            .filter { it.isNotBlank() }
            .joinToString(", ")
    }
}

@Serializable
data class JobsResponse(
    val jobs: List<Job>,
    val count: Int = 0,
    val page: Int? = null,
    val offset: Int? = null,
    val limit: Int? = null
)

fun Job.getSalaryRange(): String? {
    if (salaryMin != null && salaryMax != null) {
        val currency = if (salaryCurrency == "USD") "$" else salaryCurrency ?: ""
        val min = "${currency}${salaryMin / 1000}K"
        val max = "${currency}${salaryMax / 1000}K"
        return "$min - $max/yr"
    }
    return null
}

/** The "Promoted by the employer" line on the detail screen is only shown for promoted jobs. */
fun Job.showsPromotedLabel(): Boolean = promoted

fun Job.getLocationDisplay(): String {
    // The list API can pack several places into one city string ("Austin; New York City").
    val city = cities?.firstOrNull { it.isNotBlank() }?.substringBefore(';')?.trim()
    val country = countries?.firstOrNull { it.isNotBlank() }?.trim()
    val fromFlatFields = listOfNotNull(city, country).filter { it.isNotEmpty() }.joinToString(", ")
    return when {
        locations.isNotEmpty() -> locations.first().toDisplayString()
        fromFlatFields.isNotEmpty() -> fromFlatFields
        remote -> "Remote"
        else -> "Location not specified"
    }
}

fun Job.getTimeAgo(): String {
    if (postedAt == null) return "Recently posted"

    return try {
        val posted = Instant.parse(postedAt)
        val now = Instant.now()
        val days = Duration.between(posted, now).toDays()

        when {
            days < 1 -> "Posted today"
            days == 1L -> "Posted 1 day ago"
            days < 7 -> "Posted $days days ago"
            days < 14 -> "Posted 1 week ago"
            days < 30 -> "Posted ${days / 7} weeks ago"
            else -> "Posted ${days / 30} months ago"
        }
    } catch (e: Exception) {
        "Recently posted"
    }
}

/**
 * Text for the system share sheet. [headlineFormat] is the localized `job_share_text`
 * template (%1$s = title, %2$s = company). A blank apply URL is left out.
 */
fun Job.shareText(headlineFormat: String = "%1\$s at %2\$s"): String {
    val headline = headlineFormat.format(title.trim(), companyName.trim())
    val url = applyUrl.trim()
    return if (url.isEmpty()) headline else "$headline\n$url"
}

fun Job.getCompanyLogoUrl(): String {
    return "https://ui-avatars.com/api/?name=${companyName}&size=200&background=random&bold=true"
}