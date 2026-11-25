package com.mijo.recipebox.domain

import com.mijo.recipebox.data.local.entity.MeasureUnit
import com.mijo.recipebox.domain.shopping.Quantities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuantitiesTest {

    @Test
    fun scale_doublesQuantityForTwiceThePeople() {
        assertEquals(400.0, Quantities.scale(200.0, baseServings = 2, targetServings = 4), 0.001)
    }

    @Test
    fun scale_keepsQuantityWhenServingsAreInvalid() {
        assertEquals(200.0, Quantities.scale(200.0, baseServings = 0, targetServings = 4), 0.001)
    }

    @Test
    fun normalize_convertsKilogramsAndLiters() {
        assertEquals(1500.0 to MeasureUnit.GRAM, Quantities.normalize(1.5, MeasureUnit.KILOGRAM))
        assertEquals(250.0 to MeasureUnit.MILLILITER, Quantities.normalize(0.25, MeasureUnit.LITER))
        assertEquals(2.0 to MeasureUnit.PIECE, Quantities.normalize(2.0, MeasureUnit.PIECE))
    }

    @Test
    fun format_usesFriendlyUnits() {
        assertEquals("200 g", Quantities.format(200.0, MeasureUnit.GRAM))
        assertEquals("1.5 kg", Quantities.format(1500.0, MeasureUnit.GRAM))
        assertEquals("½ pc", Quantities.format(0.5, MeasureUnit.PIECE))
        assertEquals("2 pcs", Quantities.format(2.0, MeasureUnit.PIECE))
        assertEquals("1½ cups", Quantities.format(1.5, MeasureUnit.CUP))
        assertEquals("1 l", Quantities.format(1000.0, MeasureUnit.MILLILITER))
    }

    @Test
    fun parse_understandsDecimalsAndFractions() {
        assertEquals(2.0, Quantities.parse("2")!!, 0.001)
        assertEquals(1.5, Quantities.parse("1,5")!!, 0.001)
        assertEquals(0.5, Quantities.parse("1/2")!!, 0.001)
        assertEquals(1.5, Quantities.parse("1 1/2")!!, 0.001)
        assertEquals(0.5, Quantities.parse("½")!!, 0.001)
    }

    @Test
    fun parse_rejectsGarbage() {
        assertNull(Quantities.parse(""))
        assertNull(Quantities.parse("abc"))
        assertNull(Quantities.parse("1/0"))
        assertNull(Quantities.parse("0"))
    }
}
