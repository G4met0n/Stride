package com.meatproxy.habittracker.core.designsystem.icons

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class HabitIconRegistryTest {

    @Test
    fun `registry provides at least 200 unique vector icons`() {
        val icons = HabitIconRegistry.allIcons
        assertThat(icons.size).isAtLeast(200)
        assertThat(icons.map { it.key }.toSet().size).isEqualTo(icons.size)
    }

    @Test
    fun `searchIcons matches English keywords, labels, and categories`() {
        assertThat(HabitIconRegistry.searchIcons("water").map { it.key }).contains("water_drop")
        assertThat(HabitIconRegistry.searchIcons("gym").map { it.key }).contains("fitness_center")
        assertThat(HabitIconRegistry.searchIcons("sober").map { it.key }).contains("no_drinks")
        assertThat(HabitIconRegistry.searchIcons("anki").map { it.key }).contains("quiz")
    }

    @Test
    fun `searchEmojis matches keywords and returns curated emojis`() {
        assertThat(HabitIconRegistry.searchEmojis("yoga").map { it.emoji }).contains("🧘")
        assertThat(HabitIconRegistry.searchEmojis("water").map { it.emoji }).contains("💧")
    }

    @Test
    fun `iconForKey returns fallback icon for unknown key without crashing`() {
        val fallback = HabitIconRegistry.iconForKey("non_existent_icon_key")
        assertThat(fallback).isNotNull()
    }
}
