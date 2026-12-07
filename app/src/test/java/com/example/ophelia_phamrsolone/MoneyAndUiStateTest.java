package com.example.ophelia_phamrsolone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.ophelia_phamrsolone.util.Money;
import org.junit.Test;

/** Unit test cho tiện ích định dạng tiền tệ. */
public class MoneyAndUiStateTest {

    @Test
    public void vnd_groupsThousandsWithDots() {
        assertEquals("0 ₫", Money.vnd(0));
        assertEquals("999 ₫", Money.vnd(999));
        assertEquals("1.000 ₫", Money.vnd(1000));
        assertEquals("45.000 ₫", Money.vnd(45000));
        assertEquals("1.234.567 ₫", Money.vnd(1234567));
        assertEquals("-15.000 ₫", Money.vnd(-15000));
    }

    @Test
    public void vnd_roundsDoubleFromApi() {
        assertEquals("90.000 ₫", Money.vnd(89999.6));
        assertEquals("89.999 ₫", Money.vnd(89999.4));
    }

    @Test
    public void shortVnd() {
        assertEquals("45k", Money.shortVnd(45000));
        assertEquals("1,5tr", Money.shortVnd(1500000));
        assertEquals("2tr", Money.shortVnd(2000000));
        assertEquals("500đ", Money.shortVnd(500));
    }

}
