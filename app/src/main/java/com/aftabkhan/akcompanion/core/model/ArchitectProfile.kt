package com.aftabkhan.akcompanion.core.model

data class ArchitectBuild(
    val name: String,
    val handle: String,
    val url: String?,
    val quote: String?,
    val description: String
)

data class ArchitectChapter(
    val number: Int,
    val eraTag: String,
    val title: String,
    val preview: String,
    val body: String
)

object ArchitectProfile {
    const val NAME = "AFTAB KHAN"
    const val SUBTITLE = "SYSTEMS ARCHITECT • FULL-STACK & CYBERSECURITY"
    const val MOTTO = "MY LIFE — MY RULE"
    val CREDENTIAL_PILLS = listOf("BSc CS", "INTJ • 136 IQ", "BREAK. LEARN. REBUILD.")
    const val SUMMARY =
        "Turning raw futuristic and philosophical concepts into tangible digital systems—from full-stack platforms and native Android apps to analytical engines and digital archives."

    val CHAPTERS = listOf(
        ArchitectChapter(
            number = 1,
            eraTag = "CHAPTER 1 • AGES 4–7",
            title = "Maktab, Worship & Childhood Solitude",
            preview = "Early discipline, quiet madrasa years, and foundational isolation.",
            body = "Born into a deeply religious home where his father was a respected Maulana, maktab founder, and school principal. Placed under a strict religious routine at age 4 and sent to a strict madrasa hostel by ages 6–7, where evening hours were spent sitting alone near a quiet graveyard holding his parents' photograph—forging an early internal silence."
        ),
        ArchitectChapter(
            number = 2,
            eraTag = "CHAPTER 2 • AGES 10–12",
            title = "27 Paras, Fauqania & Sudden Loss",
            preview = "Urdu Fauqania, memorization, and the passing of his father.",
            body = "Completed Urdu Fauqania and memorized 27 Paras of the Quran before turning 12—grounding his later questioning in deep familiarity rather than ignorance. Shortly after, the passing of his father shattered the household, leaving behind sudden grief alongside unguided freedom."
        ),
        ArchitectChapter(
            number = 3,
            eraTag = "CHAPTER 3 • PUNJAB",
            title = "Darkness, Survival & Self-Made Resurgence",
            preview = "Overcoming near-fatal adversity, self-taught systems, and BSc CS.",
            body = "Fell into a severe 3-year struggle with addiction and alcohol that brought him to the brink of death. Never begged for help—self-taught mobile hardware repair, phone flashing, and financial operations, funded himself, and completed his BSc in Computer Science despite relentless societal judgment."
        ),
        ArchitectChapter(
            number = 4,
            eraTag = "CHAPTER 4 • INTJ MIND",
            title = "Code, Humans & Nature's Real Equation",
            preview = "Cybersecurity, pattern recognition, and seeing beyond masks.",
            body = "Entering cybersecurity, penetration testing, and malware analysis unlocked his INTJ (136 IQ) analytical lens. Dissecting broken systems exposed the hidden patterns behind human behavior, evolution, and unspoken transactional expectations—making false masks impossible to wear."
        ),
        ArchitectChapter(
            number = 5,
            eraTag = "CHAPTER 5 • MY MOTHER",
            title = "Where Every Cold Theory Failed",
            preview = "Unconditional endurance that pulled him back from the brink.",
            body = "Every cynical equation broke before one person—his mother. Through three years of near-fatal darkness, she endured every wound without condition or bargain and pulled him back from death—a silent debt no logic or philosophy can ever repay."
        ),
        ArchitectChapter(
            number = 6,
            eraTag = "CHAPTER 6 • SOCRATES & MACHIAVELLI",
            title = "Silence of the Room vs. The World's Noise",
            preview = "Choosing reason, focus, and independent inquiry over conformity.",
            body = "Lives an introverted, focused life absorbed in building and independent inquiry, choosing reason and evidence over blind conformity. As history proved with Socrates and Machiavelli, society rarely grants peace to anyone who reads patterns and dares to question."
        ),
        ArchitectChapter(
            number = 7,
            eraTag = "CHAPTER 7 • THE AFTAB ARCHIVE",
            title = "Break. Learn. Rebuild.",
            preview = "Channeling solitude and systems thinking into a living legacy.",
            body = "Refused to waste solitude, 27-para memory, survival, system-level thinking, and cosmic curiosity fighting noise—channeling all of it into a living legacy built so honest thinkers can keep questioning long after he is gone."
        )
    )

    const val NAZM_ORIGINAL =
        "Kamre ki khamoshi mein bhi logon ko meri aahat chubhti rahi,\n" +
            "Main bheed se alag kya chala, har zuban par meri kahani badalti rahi.\n" +
            "Sattais paaron ki tilawat se lekar brahmand ke sawalon tak,\n" +
            "Har rishta zaroorat ka sauda laga — bas ek Maa thi, jo maut ke munh se mujhe kheench laayi.\n" +
            "Machiavelli ho ya Socrates, is duniya ka dastoor purana hai —\n" +
            "Jo pattern padh le aur sawal utha de, use zamana kabhi chain se jeene nahi deta."

    const val NAZM_ENGLISH =
        "Even in the silence of my room, my footsteps unsettled people,\n" +
            "The moment I stepped away from the crowd, every tongue rewrote my story.\n" +
            "From reciting twenty-seven chapters to questioning the cosmos itself,\n" +
            "Every bond felt like a trade of need — only a Mother pulled me back from death's edge.\n" +
            "Whether Machiavelli or Socrates, this world runs on an ancient rule —\n" +
            "Whoever reads the patterns and dares to ask, the world never lets live in peace."

    val BUILDS = listOf(
        ArchitectBuild(
            name = "The Aftab Archive",
            handle = "the-aftab-archive.vercel.app",
            url = "https://the-aftab-archive.vercel.app",
            quote = "From Singularity to Consciousness — A Mind, A Universe.",
            description = "Digital legacy platform preserving philosophy and human consciousness."
        ),
        ArchitectBuild(
            name = "Personal Portfolio",
            handle = "aftab-portfolio-eta.vercel.app",
            url = "https://aftab-portfolio-eta.vercel.app",
            quote = null,
            description = "2050 cyber-architect interactive portfolio and identity vault."
        ),
        ArchitectBuild(
            name = "Orbit-AI",
            handle = "orbit-ai",
            url = null,
            quote = null,
            description = "Active AI analytics & tactical console ecosystem."
        ),
        ArchitectBuild(
            name = "Aftab Art Blog",
            handle = "aftab.art.blog",
            url = "https://aftab.art.blog",
            quote = null,
            description = "Personal dark-philosophy and independent writing publication."
        ),
        ArchitectBuild(
            name = "RUAK",
            handle = "ruak-companion",
            url = null,
            quote = null,
            description = "Flagship personal AI companion & device automation system."
        )
    )
}
