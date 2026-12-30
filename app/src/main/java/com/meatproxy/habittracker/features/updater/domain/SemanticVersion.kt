package com.meatproxy.habittracker.features.updater.domain

/**
 * Pure-Kotlin semantic version parser & comparator supporting tags like `v2.2.1`, `2.3.0`, and `v2.3.0-rc.1`.
 */
data class SemanticVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val preRelease: String? = null,
) : Comparable<SemanticVersion> {

    val normalized: String
        get() = if (preRelease.isNullOrBlank()) "$major.$minor.$patch" else "$major.$minor.$patch-$preRelease"

    override fun compareTo(other: SemanticVersion): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        if (patch != other.patch) return patch.compareTo(other.patch)
        // Stable release (preRelease == null) is always newer than a pre-release of the same X.Y.Z
        val thisPre = preRelease?.takeIf { it.isNotBlank() }
        val otherPre = other.preRelease?.takeIf { it.isNotBlank() }
        return when {
            thisPre == null && otherPre == null -> 0
            thisPre == null -> 1
            otherPre == null -> -1
            else -> comparePreRelease(thisPre, otherPre)
        }
    }

    private fun comparePreRelease(a: String, b: String): Int {
        val partsA = a.split('.')
        val partsB = b.split('.')
        val len = maxOf(partsA.size, partsB.size)
        for (i in 0 until len) {
            val segA = partsA.getOrNull(i) ?: return -1
            val segB = partsB.getOrNull(i) ?: return 1
            val numA = segA.toIntOrNull()
            val numB = segB.toIntOrNull()
            val cmp = when {
                numA != null && numB != null -> numA.compareTo(numB)
                else -> segA.compareTo(segB, ignoreCase = true)
            }
            if (cmp != 0) return cmp
        }
        return 0
    }

    companion object {
        private val VERSION_REGEX = Regex("""^[vV]?(\d+)\.(\d+)(?:\.(\d+))?(?:-([0-9A-Za-z.\-]+))?$""")

        fun parse(raw: String): SemanticVersion? {
            val match = VERSION_REGEX.matchEntire(raw.trim()) ?: return null
            val major = match.groupValues[1].toIntOrNull() ?: return null
            val minor = match.groupValues[2].toIntOrNull() ?: return null
            val patch = match.groupValues[3].takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
            val pre = match.groupValues[4].takeIf { it.isNotEmpty() }
            return SemanticVersion(major, minor, patch, pre)
        }

        fun isNewer(remoteVersion: String, currentVersion: String): Boolean {
            val remote = parse(remoteVersion) ?: return false
            val current = parse(currentVersion) ?: return false
            return remote > current
        }
    }
}
