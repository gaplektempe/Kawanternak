package id.kawanternak.app

import id.kawanternak.app.domain.InbreedingCalculator
import id.kawanternak.app.domain.PedigreeNode
import org.junit.Assert.assertEquals
import org.junit.Test

class InbreedingCalculatorTest {
    @Test
    fun unrelatedPairReturnsZero() {
        val ped = mapOf(
            "J1" to PedigreeNode("J1"),
            "B1" to PedigreeNode("B1")
        )
        assertEquals(0.0, InbreedingCalculator.calculatePairCoi("J1", "B1", ped), 0.0001)
    }

    @Test
    fun halfSiblingsReturn12Point5Percent() {
        val ped = mapOf(
            "P" to PedigreeNode("P"),
            "M1" to PedigreeNode("M1"),
            "M2" to PedigreeNode("M2"),
            "A1" to PedigreeNode("A1", fatherId = "P", motherId = "M1"),
            "A2" to PedigreeNode("A2", fatherId = "P", motherId = "M2")
        )
        assertEquals(0.125, InbreedingCalculator.calculatePairCoi("A1", "A2", ped), 0.0001)
    }

    @Test
    fun fullSiblingsReturn25Percent() {
        val ped = mapOf(
            "P" to PedigreeNode("P"),
            "M" to PedigreeNode("M"),
            "S1" to PedigreeNode("S1", fatherId = "P", motherId = "M"),
            "S2" to PedigreeNode("S2", fatherId = "P", motherId = "M")
        )
        assertEquals(0.25, InbreedingCalculator.calculatePairCoi("S1", "S2", ped), 0.0001)
    }

    @Test
    fun parentOffspringReturns25Percent() {
        val ped = mapOf(
            "P" to PedigreeNode("P"),
            "M" to PedigreeNode("M"),
            "C" to PedigreeNode("C", fatherId = "P", motherId = "M")
        )
        assertEquals(0.25, InbreedingCalculator.calculatePairCoi("P", "C", ped), 0.0001)
    }

    @Test
    fun cycleInPedigreeDoesNotStackOverflow() {
        val ped = mapOf(
            "X" to PedigreeNode("X", fatherId = "Y"),
            "Y" to PedigreeNode("Y", motherId = "X")
        )
        val result = InbreedingCalculator.calculatePairCoi("X", "Y", ped)
        assertEquals(true, result >= 0.0)
    }
}
