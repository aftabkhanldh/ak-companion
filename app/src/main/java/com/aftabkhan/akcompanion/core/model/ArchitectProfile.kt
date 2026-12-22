package com.aftabkhan.akcompanion.core.model

data class ArchitectBuild(
    val name: String,
    val handle: String,
    val url: String?,
    val quote: String?,
    val description: String
)

object ArchitectProfile {
    const val NAME = "Aftab Khan"
    const val CODENAME = "AK"
    const val IDENTITY = "Full-Stack Web & App Builder • Data Analyst • Systems Architect • Concept-to-Reality Designer"
    const val MOTTO = "MY LIFE — MY RULE"

    val BUILDS = listOf(
        ArchitectBuild(
            name = "The Aftab Archive",
            handle = "the-aftab-archive.vercel.app",
            url = "https://the-aftab-archive.vercel.app",
            quote = "From Singularity to Consciousness — A Mind, A Universe.",
            description = "Digital legacy platform preserving human thoughts and philosophy beyond mortality."
        ),
        ArchitectBuild(
            name = "Orbit-AI",
            handle = "orbit-ai",
            url = null,
            quote = null,
            description = "Active AI & systems development project."
        ),
        ArchitectBuild(
            name = "Aftab Art Blog",
            handle = "aftab.art.blog",
            url = "https://aftab.art.blog",
            quote = null,
            description = "Personal writing and dark-philosophy publication."
        )
    )
}
