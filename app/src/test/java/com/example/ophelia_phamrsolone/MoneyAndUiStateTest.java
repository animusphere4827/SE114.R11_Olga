package com.example.ophelia_phamrsolone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.ophelia_phamrsolone.ui.UiState;
import com.example.ophelia_phamrsolone.util.Money;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

/** R11: test thành phần dùng chung (format tiền, UiState). */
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

    @Test
    public void uiState_emptyListBecomesEmpty() {
        assertTrue(UiState.success(Collections.emptyList()).isEmpty());
        assertTrue(UiState.success(null).isEmpty());
        assertTrue(UiState.success(Arrays.asList(1, 2)).isSuccess());
    }

    @Test
    public void uiState_errorHasDefaultMessage() {
        UiState<Object> s = UiState.error(null);
        assertTrue(s.isError());
        assertEquals("Đã có lỗi xảy ra, vui lòng thử lại", s.message);
        assertEquals("Hết hạn", UiState.error("Hết hạn").message);
    }
}
