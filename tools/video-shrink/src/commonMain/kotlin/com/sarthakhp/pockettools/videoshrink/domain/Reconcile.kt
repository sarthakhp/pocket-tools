package com.sarthakhp.pockettools.videoshrink.domain

/** What the phone currently shows for a job's original. */
enum class Original { UNCHANGED, CHANGED, TRASHED, MISSING, MOVED }

data class Observation(
    val original: Original,
    /** The staged small file exists and has the expected size. */
    val stagedOk: Boolean,
    /** Nothing occupies the original path. */
    val targetFree: Boolean,
    /** The file at the original path is our small file. */
    val targetIsOurs: Boolean,
)

sealed interface Step {
    data object Wait : Step
    data object Place : Step
    data object Finish : Step
    data object Requeue : Step
    data class Ask(val question: Question) : Step
    data class Fail(val reason: String) : Step
}

/**
 * The next step for a job that has a staged file. Safe to call any number of times, including
 * after a crash in the middle of placing. Anything unclear waits or asks; nothing is guessed.
 */
fun nextStep(state: JobState, seen: Observation): Step {
    if (state != JobState.READY && state != JobState.PLACING && state != JobState.NEEDS_ANSWER) return Step.Wait
    if (seen.targetIsOurs) return Step.Finish
    if (!seen.stagedOk) {
        // Without the staged file a still-present original can simply be encoded again.
        return if (seen.original == Original.UNCHANGED || seen.original == Original.CHANGED) {
            Step.Requeue
        } else {
            Step.Fail("The small copy is missing. Restore the original from the Google Photos trash.")
        }
    }
    return when (seen.original) {
        Original.UNCHANGED -> Step.Wait
        Original.CHANGED -> Step.Requeue
        Original.TRASHED -> if (seen.targetFree) Step.Place else Step.Ask(Question.NAME_TAKEN)
        // Already placing means the deletion was seen before, so a purged trash is fine.
        Original.MISSING -> when {
            state != JobState.PLACING -> Step.Ask(Question.ORIGINAL_MISSING)
            seen.targetFree -> Step.Place
            else -> Step.Ask(Question.NAME_TAKEN)
        }
        Original.MOVED -> Step.Ask(Question.ORIGINAL_MOVED)
    }
}

/**
 * Whether a job may be dropped along with its small copy. Once a small copy exists, it goes only
 * while the original is still on the phone. Otherwise it could be the last copy outside the trash.
 */
fun mayDiscard(state: JobState, original: Original): Boolean = when (state) {
    JobState.READY, JobState.NEEDS_ANSWER ->
        original == Original.UNCHANGED || original == Original.CHANGED || original == Original.MOVED
    JobState.PLACING -> false
    else -> true
}
