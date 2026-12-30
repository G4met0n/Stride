package com.meatproxy.habittracker.features.updater.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppUpdaterDomainTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `SemanticVersion parses tags and compares major, minor, patch, and prerelease accurately`() {
        assertThat(SemanticVersion.parse("v2.2.1")).isEqualTo(SemanticVersion(2, 2, 1, null))
        assertThat(SemanticVersion.parse("2.3")).isEqualTo(SemanticVersion(2, 3, 0, null))
        assertThat(SemanticVersion.parse("v2.3.0-beta.1")).isEqualTo(SemanticVersion(2, 3, 0, "beta.1"))
        assertThat(SemanticVersion.parse("not-a-version")).isNull()

        assertThat(SemanticVersion.isNewer("v2.3.0", "2.2.1")).isTrue()
        assertThat(SemanticVersion.isNewer("v2.2.2", "2.2.1")).isTrue()
        assertThat(SemanticVersion.isNewer("v3.0.0", "2.9.9")).isTrue()
        assertThat(SemanticVersion.isNewer("v2.2.1", "2.2.1")).isFalse()
        assertThat(SemanticVersion.isNewer("v2.1.0", "2.2.1")).isFalse()
        // Stable release is newer than prerelease of same X.Y.Z, and prerelease is not newer than stable
        assertThat(SemanticVersion.isNewer("v2.3.0", "2.3.0-rc.1")).isTrue()
        assertThat(SemanticVersion.isNewer("v2.3.0-rc.1", "2.3.0")).isFalse()
    }

    @Test
    fun `Sha256Verifier parses SHA256SUMS and verifies matching and corrupted files`() {
        val sampleFile = tempFolder.newFile("Stride-v2.3.0.apk")
        sampleFile.writeText("stride-apk-binary-payload-v2.3.0")
        val actualHash = Sha256Verifier.computeSha256(sampleFile)

        val sumsTxt = """
            0000000000000000000000000000000000000000000000000000000000000000  other.apk
            ${actualHash.uppercase()}  Stride-v2.3.0.apk
        """.trimIndent()

        val parsed = Sha256Verifier.parseExpectedHash(sumsTxt, "Stride-v2.3.0.apk")
        assertThat(parsed).isEqualTo(actualHash)
        assertThat(Sha256Verifier.verifyFile(sampleFile, parsed!!)).isTrue()

        // Binary-mode prefix (`*Stride-v2.3.0.apk`) also parses cleanly
        assertThat(
            Sha256Verifier.parseExpectedHash("$actualHash *Stride-v2.3.0.apk", "Stride-v2.3.0.apk"),
        ).isEqualTo(actualHash)

        // Tampered file fails verification
        sampleFile.appendText("corrupted")
        assertThat(Sha256Verifier.verifyFile(sampleFile, parsed)).isFalse()
    }

    @Test
    fun `ReleaseParser extracts APK and SHA256SUMS assets and rejects drafts or missing APKs`() {
        val validJson = """
            {
              "tag_name": "v2.3.0",
              "name": "Stride v2.3.0",
              "body": "## Highlights\n- In-app updater",
              "draft": false,
              "prerelease": false,
              "published_at": "2026-12-30T01:00:00Z",
              "html_url": "https://github.com/G4met0n/Stride/releases/tag/v2.3.0",
              "assets": [
                {
                  "name": "SHA256SUMS.txt",
                  "size": 84,
                  "browser_download_url": "https://github.com/G4met0n/Stride/releases/download/v2.3.0/SHA256SUMS.txt"
                },
                {
                  "name": "Stride-v2.3.0.apk",
                  "size": 3670016,
                  "browser_download_url": "https://github.com/G4met0n/Stride/releases/download/v2.3.0/Stride-v2.3.0.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = ReleaseParser.parseLatestRelease(validJson).getOrThrow()
        assertThat(parsed.versionName).isEqualTo("2.3.0")
        assertThat(parsed.apkFileName).isEqualTo("Stride-v2.3.0.apk")
        assertThat(parsed.apkSizeBytes).isEqualTo(3_670_016L)
        assertThat(parsed.checksumDownloadUrl).endsWith("SHA256SUMS.txt")

        // Draft release rejected
        val draftJson = validJson.replace("\"draft\": false", "\"draft\": true")
        assertThat(ReleaseParser.parseLatestRelease(draftJson).isFailure).isTrue()

        // Non-HTTPS download URL rejected
        val httpJson = validJson.replace("https://github.com", "http://github.com")
        assertThat(ReleaseParser.parseLatestRelease(httpJson).isFailure).isTrue()
    }

    @Test
    fun `parseLatestFromList ignores pre-releases by default and selects them when enabled`() {
        val listJson = """
            [
              {
                "tag_name": "v2.4.0-beta.10",
                "draft": false,
                "prerelease": true,
                "assets": [
                  { "name": "Stride-v2.4.0-beta.10.apk", "size": 3600000, "browser_download_url": "https://github.com/G4met0n/Stride/releases/download/v2.4.0-beta.10/Stride-v2.4.0-beta.10.apk" }
                ]
              },
              {
                "tag_name": "v2.4.0-beta.2",
                "draft": false,
                "prerelease": true,
                "assets": [
                  { "name": "Stride-v2.4.0-beta.2.apk", "size": 3600000, "browser_download_url": "https://github.com/G4met0n/Stride/releases/download/v2.4.0-beta.2/Stride-v2.4.0-beta.2.apk" }
                ]
              },
              {
                "tag_name": "v2.3.1",
                "draft": false,
                "prerelease": false,
                "assets": [
                  { "name": "Stride-v2.3.1.apk", "size": 3500000, "browser_download_url": "https://github.com/G4met0n/Stride/releases/download/v2.3.1/Stride-v2.3.1.apk" }
                ]
              }
            ]
        """.trimIndent()

        // Default: stable only -> picks v2.3.1 and ignores both betas
        val stableOnly = ReleaseParser.parseLatestFromList(listJson, includePreReleases = false).getOrThrow()
        assertThat(stableOnly.versionName).isEqualTo("2.3.1")
        assertThat(stableOnly.isPreRelease).isFalse()

        // Opt-in: includes pre-releases -> picks v2.4.0-beta.10 over v2.4.0-beta.2 and v2.3.1
        val withPre = ReleaseParser.parseLatestFromList(listJson, includePreReleases = true).getOrThrow()
        assertThat(withPre.versionName).isEqualTo("2.4.0-beta.10")
        assertThat(withPre.isPreRelease).isTrue()

        // Numeric pre-release comparison: beta.10 > beta.2
        assertThat(SemanticVersion.isNewer("v2.4.0-beta.10", "2.4.0-beta.2")).isTrue()
        assertThat(SemanticVersion.isNewer("v2.4.0-beta.2", "2.4.0-beta.10")).isFalse()
    }
}
