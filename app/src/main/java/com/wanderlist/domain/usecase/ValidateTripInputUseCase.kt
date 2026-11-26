package com.wanderlist.domain.usecase

import javax.inject.Inject

enum class TripNameError { EMPTY, TOO_LONG }

/** Walidacja formularza wycieczki: nazwa jest wymagana i ma co najwyżej [MAX_NAME_LENGTH] znaków. */
class ValidateTripInputUseCase @Inject constructor() {
    /** Zwraca błąd nazwy albo null, gdy nazwa jest poprawna. */
    operator fun invoke(name: String): TripNameError? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> TripNameError.EMPTY
            trimmed.length > MAX_NAME_LENGTH -> TripNameError.TOO_LONG
            else -> null
        }
    }

    companion object {
        const val MAX_NAME_LENGTH = 60
    }
}
