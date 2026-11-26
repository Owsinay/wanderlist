package com.wanderlist.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidateTripInputUseCaseTest {
    private val validate = ValidateTripInputUseCase()

    @Test
    fun `valid name passes`() = assertNull(validate("Weekend w Krakowie"))

    @Test
    fun `empty name is rejected`() = assertEquals(TripNameError.EMPTY, validate(""))

    @Test
    fun `blank name is rejected`() = assertEquals(TripNameError.EMPTY, validate("   "))

    @Test
    fun `name is trimmed before length check`() =
        assertNull(validate("  " + "a".repeat(ValidateTripInputUseCase.MAX_NAME_LENGTH) + "  "))

    @Test
    fun `too long name is rejected`() =
        assertEquals(TripNameError.TOO_LONG, validate("a".repeat(ValidateTripInputUseCase.MAX_NAME_LENGTH + 1)))
}
