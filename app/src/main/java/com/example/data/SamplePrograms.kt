package com.example.data

object SamplePrograms {
    val kotlinDeveloperCourse = ParsedProgramData(
        title = "Kotlin & Jetpack Compose Essentials",
        description = "A comprehensive 4-week roadmap to master modern native Android development from scratch using Jetpack Compose and Room.",
        durationText = "4 Weeks",
        tasks = listOf(
            ParsedTaskData("Week 1", "Kotlin Basics & OOP", "Learn variables, control flow, functions, null safety, and Object-Oriented Programming concepts in Kotlin.", 0),
            ParsedTaskData("Week 1", "Setup Android Studio", "Download Android Studio, create a new project, configure Gradle, and run a basic Hello World app.", 1),
            ParsedTaskData("Week 2", "Introduction to Jetpack Compose", "Understand Composable functions, State management, Modifier, and building simple layouts with Column and Row.", 2),
            ParsedTaskData("Week 2", "Material 3 Design Guidelines", "Configure a customized Theme.kt, apply dynamic color schemes, and build clean, responsive Card layouts.", 3),
            ParsedTaskData("Week 3", "MVVM & LiveData/StateFlow", "Architect your app using Model-View-ViewModel (MVVM) and observe UI states reactively using StateFlow.", 4),
            ParsedTaskData("Week 3", "Room Database Integration", "Configure Entity classes, DAO queries, and implement local SQLite storage to persist your user's data.", 5),
            ParsedTaskData("Week 4", "Network calls with Retrofit", "Fetch REST API data, configure OkHttpClient timeouts, handle network states, and display data reactively.", 6),
            ParsedTaskData("Week 4", "Build & Export APK", "Perform final code linting, run unit tests, and assemble a signed APK ready for testing on a physical device.", 7)
        )
    )

    val personalFinanceReset = ParsedProgramData(
        title = "7-Day Personal Finance Reset",
        description = "Gain complete control of your financial health, create a bulletproof monthly budget, and establish automated saving habits.",
        durationText = "7 Days",
        tasks = listOf(
            ParsedTaskData("Day 1", "Expense Tracking Audit", "List every expense from the last 30 days to categorize where your money is actually going.", 0),
            ParsedTaskData("Day 2", "Define Financial Goals", "Set concrete short-term (e.g., emergency fund) and long-term (e.g., retirement, travel) financial milestones.", 1),
            ParsedTaskData("Day 3", "The 50/30/20 Budget Setup", "Create a monthly budget dividing your income: 50% Needs, 30% Wants, and 20% Savings/Debt payoff.", 2),
            ParsedTaskData("Day 4", "Subscription Purge", "Review and cancel all unused or under-utilized digital subscriptions and memberships.", 3),
            ParsedTaskData("Day 5", "Establish Emergency Fund", "Set up a high-yield savings account and transfer your first deposit, aiming for 3-6 months of expenses.", 4),
            ParsedTaskData("Day 6", "Automate Transfers", "Configure auto-transfers from your paycheck directly into savings and investment accounts on payday.", 5),
            ParsedTaskData("Day 7", "Create Monthly Review Habit", "Schedule a recurring calendar event to audit your finances and budget performance at the end of every month.", 6)
        )
    )

    val fitnessHabits = ParsedProgramData(
        title = "3-Month Healthy Habits Kickstart",
        description = "A structured fitness and nutrition journey to improve cardiovascular stamina, build muscle, and optimize sleep hygiene.",
        durationText = "3 Months",
        tasks = listOf(
            ParsedTaskData("Month 1", "Establish Daily Step Goal", "Consistently hit a minimum of 8,000 steps per day to build an active movement baseline.", 0),
            ParsedTaskData("Month 1", "Cardio Conditioning", "Do 3 weekly sessions of 30-minute moderate-intensity cardio (brisk walking, cycling, or jogging).", 1),
            ParsedTaskData("Month 2", "Introduction to Strength Training", "Start a 3-day full-body resistance routine targeting major muscle groups with bodyweight or dumbbells.", 2),
            ParsedTaskData("Month 2", "Hydration & Nutrition Pivot", "Drink at least 2.5L of water daily and ensure every meal contains a lean protein source and green vegetables.", 3),
            ParsedTaskData("Month 3", "Sleep Hygiene Optimization", "Establish a strict bedtime routine, avoid screens 1 hour before sleep, and target 7-8 hours of deep rest.", 4),
            ParsedTaskData("Month 3", "Sustain & Progress Review", "Perform a body composition, endurance, and strength audit, and formulate your plan to sustain these active habits.", 5)
        )
    )

    val allSamples = listOf(kotlinDeveloperCourse, personalFinanceReset, fitnessHabits)
}

data class ParsedProgramData(
    val title: String,
    val description: String,
    val durationText: String,
    val tasks: List<ParsedTaskData>
)

data class ParsedTaskData(
    val phaseName: String,
    val title: String,
    val description: String,
    val orderIndex: Int
)
