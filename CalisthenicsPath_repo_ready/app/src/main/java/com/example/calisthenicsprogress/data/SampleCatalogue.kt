package com.example.calisthenicsprogress.data

/** Original demonstration catalogue. It is not the proprietary Awaken catalogue. */
object SampleCatalogue {
    fun exercises(): List<Exercise> = listOf(
        // PUSH
        Exercise("push-wall", "Wall push-up", "Push", 1, 15, "reps", "A beginner horizontal push pattern."),
        Exercise("push-incline", "Incline push-up", "Push", 2, 12, "reps", "A gradually lower incline increases the challenge.", "push-wall"),
        Exercise("push-knee", "Knee push-up", "Push", 3, 12, "reps", "A modified push-up variation.", "push-incline"),
        Exercise("push-standard", "Push-up", "Push", 4, 15, "reps", "A foundational bodyweight push.", "push-knee"),
        Exercise("push-diamond", "Diamond push-up", "Push", 5, 8, "reps", "A closer-hand push-up variation.", "push-standard"),
        Exercise("push-pike", "Pike push-up", "Push", 6, 8, "reps", "A more vertical pushing pattern.", "push-standard", "Core: Hollow hold"),
        Exercise("push-decline", "Decline push-up", "Push", 7, 10, "reps", "An elevated-feet push-up variation.", "push-diamond"),
        Exercise("push-archer", "Archer push-up", "Push", 8, 5, "reps", "An advanced side-to-side push-up variation.", "push-decline"),

        // PULL
        Exercise("pull-hang", "Dead hang", "Pull", 1, 30, "sec", "A basic bar hang for grip and shoulder preparation."),
        Exercise("pull-scapular", "Scapular pull-up", "Pull", 2, 8, "reps", "A controlled shoulder-blade movement while hanging.", "pull-hang"),
        Exercise("pull-row", "Inverted row", "Pull", 3, 10, "reps", "A horizontal pulling exercise using a secure low bar.", "pull-scapular"),
        Exercise("pull-negative", "Negative pull-up", "Pull", 4, 3, "reps", "A controlled lowering progression; use a safe setup.", "pull-row"),
        Exercise("pull-chin", "Chin-up", "Pull", 5, 5, "reps", "An underhand vertical pull.", "pull-negative", "Core: Hollow hold"),
        Exercise("pull-up", "Pull-up", "Pull", 6, 5, "reps", "A foundational overhand vertical pull.", "pull-chin"),
        Exercise("pull-wide", "Wide-grip pull-up", "Pull", 7, 5, "reps", "A wider-grip pull-up variation.", "pull-up"),
        Exercise("pull-archer", "Archer pull-up", "Pull", 8, 2, "reps", "An advanced unilateral pulling progression.", "pull-wide"),

        // CORE
        Exercise("core-plank", "Plank", "Core", 1, 30, "sec", "A basic trunk-stability hold."),
        Exercise("core-hollow", "Hollow hold", "Core", 2, 20, "sec", "A bodyline hold; keep the effort controlled.", "core-plank"),
        Exercise("core-knee", "Lying knee raise", "Core", 3, 12, "reps", "A controlled abdominal movement.", "core-hollow"),
        Exercise("core-leg", "Lying leg raise", "Core", 4, 10, "reps", "A straight-leg variation; use a comfortable range.", "core-knee"),
        Exercise("core-hang-knee", "Hanging knee raise", "Core", 5, 8, "reps", "A hanging trunk exercise.", "core-leg", "Pull: Dead hang"),
        Exercise("core-lsit-tuck", "Tuck L-sit", "Core", 6, 10, "sec", "A tucked support hold on stable parallel supports.", "core-hang-knee"),
        Exercise("core-lsit", "L-sit", "Core", 7, 5, "sec", "A demanding straight-leg support hold.", "core-lsit-tuck"),
        Exercise("core-toes", "Toes-to-bar", "Core", 8, 5, "reps", "An advanced hanging movement; build up gradually.", "core-lsit"),

        // LEGS
        Exercise("legs-squat", "Bodyweight squat", "Legs", 1, 15, "reps", "A foundational squat pattern."),
        Exercise("legs-lunge", "Reverse lunge", "Legs", 2, 10, "reps", "A controlled single-leg pattern per side.", "legs-squat"),
        Exercise("legs-split", "Split squat", "Legs", 3, 10, "reps", "A stationary single-leg strength exercise.", "legs-lunge"),
        Exercise("legs-calf", "Single-leg calf raise", "Legs", 4, 12, "reps", "A controlled calf raise per side.", "legs-split"),
        Exercise("legs-step", "Step-up", "Legs", 5, 10, "reps", "Use a stable, low step and controlled movement.", "legs-calf"),
        Exercise("legs-shrimp", "Assisted shrimp squat", "Legs", 6, 5, "reps", "A supported single-leg squat progression.", "legs-step"),
        Exercise("legs-pistol-box", "Box pistol squat", "Legs", 7, 5, "reps", "A range-limited single-leg squat progression.", "legs-shrimp", "Core: Plank"),
        Exercise("legs-pistol", "Pistol squat", "Legs", 8, 3, "reps", "An advanced single-leg squat; only progress when ready.", "legs-pistol-box")
    )
}
