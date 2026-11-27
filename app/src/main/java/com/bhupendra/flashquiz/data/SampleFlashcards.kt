package com.bhupendra.flashquiz.data

object SampleFlashcards {
    data class SeedCard(
        val question: String,
        val answer: String,
        val category: String
    )

    val defaults: List<SeedCard> = listOf(
        SeedCard(
            question = "What does HTML stand for and what is its main role in web development?",
            answer = "HyperText Markup Language. It defines the semantic structure and content of web pages using elements like headings, paragraphs, links, and forms.",
            category = "HTML & CSS"
        ),
        SeedCard(
            question = "What is the difference between Flexbox and CSS Grid?",
            answer = "Flexbox is a one-dimensional layout system for rows or columns, whereas CSS Grid is a two-dimensional layout system that manages both rows and columns simultaneously.",
            category = "HTML & CSS"
        ),
        SeedCard(
            question = "What is the difference between let, const, and var in JavaScript?",
            answer = "var is function-scoped and hoisted, whereas let and const are block-scoped. Variables declared with const cannot be reassigned after initialization.",
            category = "JavaScript"
        ),
        SeedCard(
            question = "How does localStorage work in modern web browsers?",
            answer = "localStorage stores key-value string pairs persistently in the browser with no expiration date, keeping data intact even after the browser is closed and reopened.",
            category = "JavaScript"
        ),
        SeedCard(
            question = "What is Jetpack Compose in Android development?",
            answer = "Jetpack Compose is Android's modern declarative UI toolkit in Kotlin that lets developers describe UI components directly as @Composable functions.",
            category = "Android"
        ),
        SeedCard(
            question = "Why do we use a ViewModel alongside StateFlow in Android apps?",
            answer = "ViewModel preserves UI state across configuration changes like screen rotations, while StateFlow exposes reactive state updates safely to the UI lifecycle.",
            category = "Android"
        ),
        SeedCard(
            question = "What is the time complexity of binary search on a sorted array?",
            answer = "O(log n), because each comparison eliminates half of the remaining search interval.",
            category = "Computer Science"
        ),
        SeedCard(
            question = "What is the purpose of Git commits and branches?",
            answer = "Commits record snapshots of code changes over time, while branches let developers build and test features independently before merging into the main codebase.",
            category = "General"
        )
    )
}
