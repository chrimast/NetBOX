// Copyright 2026, AsteriskBOX contributors
// SPDX-License-Identifier: GPL-3.0

package engine.singbox.config

import app.AppState
import app.CustomResourceFileState
import app.managedCustomRuleSetTag
import app.modes.RunModeTproxy
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SingBoxManagedRuleSetTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val resource = CustomResourceFileState(42, "test.srs", " https://example.com/rules ")
    private val tag = managedCustomRuleSetTag(resource.id, resource.name)
    private val state = AppState(
        customResourceFiles = listOf(resource),
        enableResourceCoreAutoUpdate = true,
        resourceAutoUpdateInterval = "0,25",
        storeFakeIp = false,
    )

    @Test
    fun runtimeUsesAlpha15RemoteSchemaAndEnablesCache() {
        val seed = temp.newFile(resource.name)
        val config = configFor(seed)
        assertEquals(
            Json.parseToJsonElement(
                """{"type":"remote","tag":"$tag","format":"binary","url":"https://example.com/rules",
                    "initial_path":"${seed.absolutePath}","http_client":{"detour":"$APP_GLOBAL_SELECTOR"},
                    "update_interval":"900s"}""",
            ),
            config.ruleSet(),
        )
        assertEquals(Json.parseToJsonElement("""{"cache_file":{"enabled":true}}"""), config["experimental"])
    }

    @Test
    fun stagedCandidateIsLocalAndValidationOmitsTheRemoteDetour() {
        val seed = temp.newFile(resource.name)
        val candidate = temp.newFile("staged.tmp").apply { writeText("candidate") }
        val validation = configFor(seed, overrides = mapOf(resource.id to candidate), exposePorts = false)
        assertEquals(
            Json.parseToJsonElement(
                """{"type":"local","tag":"$tag","format":"binary","path":"${candidate.absolutePath}"}""",
            ),
            validation.ruleSet(),
        )
        assertEquals(Json.parseToJsonElement("{}"), configFor(seed, exposePorts = false).ruleSet().jsonObject["http_client"])
    }

    @Test
    fun disabledOrInvalidSettingsAndLocalSourcesKeepLocalPaths() {
        val seed = temp.newFile(resource.name)
        val variants = listOf(
            state.copy(enableResourceCoreAutoUpdate = false),
            state.copy(resourceAutoUpdateInterval = "0"),
            state.copy(customResourceFiles = listOf(resource.copy(url = ""))),
            state.copy(customResourceFiles = listOf(resource.copy(url = "https://"))),
        )
        variants.forEach { variant ->
            val config = configFor(seed, variant)
            assertEquals(
                Json.parseToJsonElement(
                    """{"type":"local","tag":"$tag","format":"binary","path":"${seed.absolutePath}"}""",
                ),
                config.ruleSet(),
            )
            assertNull(config["experimental"])
        }
    }

    @Test
    fun missingSeedsAndHostsAreOmittedAndRootStillCaches() {
        val hosts = temp.newFile("sample.hosts")
        val settings = state.copy(customResourceFiles = listOf(resource, CustomResourceFileState(43, hosts.name, resource.url)))
        val managedRuleSets = compileManagedRuleSets(settings, listOf(hosts), emptyMap(), exposePorts = true)
        assertEquals(emptyList<SingBoxManagedRuleSet>(), managedRuleSets)
        val root = SingBoxConfigCompiler.compileGeneratedRoot(
            appState = settings.copy(enableResourceCoreAutoUpdate = false),
            runMode = RunModeTproxy,
        )
        assertEquals(Json.parseToJsonElement("""{"cache_file":{"enabled":true}}"""), root["experimental"])
    }

    private fun configFor(
        seed: File,
        settings: AppState = state,
        overrides: Map<Int, File> = emptyMap(),
        exposePorts: Boolean = true,
    ) = SingBoxConfigCompiler.compileGeneratedRoot(
        appState = settings,
        exposePorts = exposePorts,
        managedRuleSets = compileManagedRuleSets(settings, listOf(seed), overrides, exposePorts),
    )

    private fun JsonObject.ruleSet() =
        getValue("route").jsonObject.getValue("rule_set").jsonArray.single()
}
