package dev.ronellsalunke.modellm

import androidx.sqlite.db.SupportSQLiteProgram
import androidx.sqlite.db.SupportSQLiteQuery
import dev.ronellsalunke.modellm.data.model.Capability
import dev.ronellsalunke.modellm.data.model.Modality
import dev.ronellsalunke.modellm.data.model.ModelFilters
import dev.ronellsalunke.modellm.data.remote.CatalogJson
import dev.ronellsalunke.modellm.data.remote.dto.CostDto
import dev.ronellsalunke.modellm.data.remote.dto.LimitDto
import dev.ronellsalunke.modellm.data.remote.dto.ModalitiesDto
import dev.ronellsalunke.modellm.data.remote.dto.ModelDto
import dev.ronellsalunke.modellm.data.remote.dto.ProviderDto
import dev.ronellsalunke.modellm.data.remote.dto.ReasoningOptionDto
import dev.ronellsalunke.modellm.data.remote.dto.SearchIndexItemDto
import dev.ronellsalunke.modellm.data.repository.CatalogQueryBuilder
import java.lang.reflect.Modifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogInvariantsTest {
    private data class FilterCase(
        val filter: ModelFilters,
        val canonicalPredicate: String,
        val expectedArgs: List<Any?>,
        val modelPredicate: String? = null,
    )

    @Test
    fun remoteDtosDecodeEmptyJsonObjects() {
        assertEquals(ProviderDto(), CatalogJson.decodeFromString<ProviderDto>("{}"))
        assertEquals(ModelDto(), CatalogJson.decodeFromString<ModelDto>("{}"))
        assertEquals(LimitDto(), CatalogJson.decodeFromString<LimitDto>("{}"))
        assertEquals(ModalitiesDto(), CatalogJson.decodeFromString<ModalitiesDto>("{}"))
        assertEquals(CostDto(), CatalogJson.decodeFromString<CostDto>("{}"))
        assertEquals(ReasoningOptionDto(), CatalogJson.decodeFromString<ReasoningOptionDto>("{}"))
        assertEquals(SearchIndexItemDto(), CatalogJson.decodeFromString<SearchIndexItemDto>("{}"))
    }

    @Test
    fun modelFiltersFieldsAreAppliedInQueryBuilders() {
        val declaredFields =
            ModelFilters::class.java.declaredFields
                .filterNot { it.isSynthetic || Modifier.isStatic(it.modifiers) }
                .map { it.name }
                .toSet()

        assertEquals(
            "Every ModelFilters field must be covered by CatalogInvariantsTest",
            declaredFields,
            filterCases.keys,
        )

        filterCases.forEach { (field, case) ->
            val canonicalQuery = CatalogQueryBuilder.buildCanonicalQuery("", case.filter)
            assertTrue(
                "buildCanonicalQuery must apply ModelFilters.$field",
                canonicalQuery.sql.contains("WHERE ") &&
                    canonicalQuery.sql.contains(case.canonicalPredicate),
            )
            assertEquals(
                "buildCanonicalQuery bound args mismatch for ModelFilters.$field",
                case.expectedArgs,
                canonicalQuery.boundArgs(),
            )
            val modelPredicate = case.modelPredicate ?: return@forEach
            val modelQuery = CatalogQueryBuilder.buildModelQuery("", case.filter)
            assertTrue(
                "buildModelQuery must apply ModelFilters.$field",
                modelQuery.sql.contains("WHERE ") && modelQuery.sql.contains(modelPredicate),
            )
            assertEquals(
                "buildModelQuery bound args mismatch for ModelFilters.$field",
                case.expectedArgs,
                modelQuery.boundArgs(),
            )
        }
    }

    private fun SupportSQLiteQuery.boundArgs(): List<Any?> {
        val program = RecordingProgram()
        bindTo(program)
        return (1..argCount).map { program.bindings[it] }
    }

    private class RecordingProgram : SupportSQLiteProgram {
        val bindings = mutableMapOf<Int, Any?>()

        override fun bindNull(index: Int) {
            bindings[index] = null
        }

        override fun bindLong(index: Int, value: Long) {
            bindings[index] = value
        }

        override fun bindDouble(index: Int, value: Double) {
            bindings[index] = value
        }

        override fun bindString(index: Int, value: String) {
            bindings[index] = value
        }

        override fun bindBlob(index: Int, value: ByteArray) {
            bindings[index] = value
        }

        override fun clearBindings() {
            bindings.clear()
        }

        override fun close() = Unit
    }

    private val filterCases: Map<String, FilterCase> = mapOf(
        "providerIds" to FilterCase(
            ModelFilters(providerIds = setOf("openai")),
            "WHERE providerId IN (?)",
            listOf("openai"),
            "WHERE m.providerId IN (?)",
        ),
        "inputModalities" to FilterCase(
            ModelFilters(inputModalities = setOf(Modality.Image)),
            "WHERE c.supportsImageInput = 1",
            emptyList(),
            "WHERE m.supportsImageInput = 1",
        ),
        "capabilities" to FilterCase(
            ModelFilters(capabilities = setOf(Capability.Reasoning)),
            "WHERE c.reasoning = 1",
            emptyList(),
            "WHERE m.reasoning = 1",
        ),
        "openWeights" to FilterCase(
            ModelFilters(openWeights = true),
            "WHERE c.openWeights = ?",
            listOf(1L),
            "WHERE m.openWeights = ?",
        ),
        "decisionOnly" to FilterCase(
            ModelFilters(decisionOnly = true),
            "WHERE LOWER(c.modelType) = ?",
            listOf("decision"),
            "WHERE LOWER(m.modelType) = ?",
        ),
        "statuses" to FilterCase(
            ModelFilters(statuses = setOf("deprecated")),
            "AND m.status IN (?)",
            listOf("deprecated"),
            "WHERE m.status IN (?)",
        ),
        "knowledgeAfter" to FilterCase(
            ModelFilters(knowledgeAfter = "2024-01"),
            "WHERE c.knowledge >= ?",
            listOf("2024-01"),
            "WHERE m.knowledge >= ?",
        ),
        "knowledgeBefore" to FilterCase(
            ModelFilters(knowledgeBefore = "2025-12"),
            "WHERE c.knowledge <= ?",
            listOf("2025-12"),
            "WHERE m.knowledge <= ?",
        ),
        "labIds" to FilterCase(
            ModelFilters(labIds = setOf("openai")),
            "WHERE c.labId IN (?)",
            listOf("openai"),
        ),
    )
}
