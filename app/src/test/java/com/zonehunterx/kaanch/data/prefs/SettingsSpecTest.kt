package com.zonehunterx.kaanch.data.prefs

import org.junit.Test

class SettingsSpecTest {

    @Test
    fun `defaults contain every key`() {
        val keys = SettingsSpec.defs.map { it.key }.toSet()
        assert(keys.all { SettingsSpec.defaults.containsKey(it) }) { "every key has a default" }
    }

    @Test
    fun `def finds by key`() {
        assert(SettingsSpec.def("theme.mode")?.key == "theme.mode")
        assert(SettingsSpec.def("nonexistent.key") == null)
    }

    @Test
    fun `sectionDefs filters correctly`() {
        val appearance = SettingsSpec.sectionDefs(com.zonehunterx.kaanch.data.prefs.SettingSection.APPEARANCE)
        assert(appearance.all { it.section == com.zonehunterx.kaanch.data.prefs.SettingSection.APPEARANCE })
        assert(appearance.none { it.hidden })
    }

    @Test
    fun `sectionHiddenDefs returns hidden`() {
        val hidden = SettingsSpec.sectionHiddenDefs(com.zonehunterx.kaanch.data.prefs.SettingSection.PRIVACY)
        assert(hidden.any { it.key == "ui.onboardingDone" }) { "onboardingDone is hidden" }
    }

    @Test
    fun `defaultOf returns default`() {
        assert(SettingsSpec.defaultOf("theme.mode") == "system")
        assert(SettingsSpec.defaultOf("missing") == "")
    }

    @Test
    fun `blank defaults are only the intentional free-text fields`() {
        val blank = SettingsSpec.defs.filter { it.defaultValue.isBlank() }.map { it.key }.toSet()
        assert(blank == setOf("tags.splitExceptions", "audio.eqBands")) { "unexpected blank defaults: $blank" }
    }

    @Test
    fun `every choice def has at least one choice`() {
        SettingsSpec.defs.filter { it.kind == com.zonehunterx.kaanch.data.prefs.SettingKind.CHOICE }
            .forEach { def -> assert(def.choices.isNotEmpty()) { "${def.key} choice has no options" } }
    }
}
