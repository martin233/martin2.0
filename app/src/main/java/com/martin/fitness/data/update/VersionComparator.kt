package com.martin.fitness.data.update

object VersionComparator {

    /**
     * Parses a SemVer-like string (stripping leading 'v'/'V' and any '-prerelease' or '+build' suffix)
     * into numeric version components. E.g. "v1.10.2" -> [1, 10, 2], "v2.0" -> [2, 0].
     */
    fun parseVersion(raw: String): List<Int> {
        val normalized = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
            .trim()
        if (normalized.isEmpty()) return listOf(0)
        return normalized.split(".").map { segment ->
            segment.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    /**
     * Compares [remoteVersion] against [currentVersion].
     * Returns > 0 if remote is newer, 0 if equal, < 0 if remote is older.
     */
    fun compare(remoteVersion: String, currentVersion: String): Int {
        val remoteParts = parseVersion(remoteVersion)
        val currentParts = parseVersion(currentVersion)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }

    fun isUpdateAvailable(remoteTag: String, currentVersionName: String): Boolean =
        compare(remoteTag, currentVersionName) > 0
}
