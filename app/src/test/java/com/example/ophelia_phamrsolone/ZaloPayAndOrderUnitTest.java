package com.example.ophelia_phamrsolone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.example.ophelia_phamrsolone.api.dto.AddressDto;
import com.example.ophelia_phamrsolone.api.dto.CreateOrderItemDto;
import com.example.ophelia_phamrsolone.api.dto.CreateOrderRequestDto;
import com.example.ophelia_phamrsolone.api.dto.CreateOrderResponseDto;
import com.example.ophelia_phamrsolone.api.dto.CreateZaloPayRequestDto;
import com.example.ophelia_phamrsolone.api.dto.CreateZaloPayResponseDto;
import com.example.ophelia_phamrsolone.zalopay.AppInfo;
import com.example.ophelia_phamrsolone.zalopay.HMacUtil;
import com.example.ophelia_phamrsolone.zalopay.ZaloPayHelper;
import com.google.gson.Gson;
import java.util.Collections;
import org.junit.Test;

public class ZaloPayAndOrderUnitTest {

    @Test
    public void testHmacSHA256Signature() {
        String key = "test_secret_key";
        String data = "app_id=2553&amount=50000";
        String mac = HMacUtil.hmacSHA256Hex(key, data);
        assertNotNull(mac);
        assertEquals(64, mac.length()); // SHA-256 hex string is exactly 64 characters
    }

    @Test
    public void testGenerateAppTransIdFormat() {
        long orderId = 12345L;
        String transId = ZaloPayHelper.generateAppTransId(orderId);
        assertNotNull(transId);
        // Format is yyMMdd_orderId_suffix
        assertTrue(transId.contains("_" + orderId + "_"));
    }

    @Test
    public void testCreateOrderRequestDtoSerialization() {
        Gson gson = new Gson();
        AddressDto address = new AddressDto("12 Nguyễn Văn Bảo, Gò Vấp", 106.6875, 10.8222);
        CreateOrderItemDto item = new CreateOrderItemDto(1L, 2);
        CreateOrderRequestDto req = new CreateOrderRequestDto(
                1L,
                Collections.singletonList(item),
                "ZaloPay",
                address,
                "Giao sảnh A"
        );

        String json = gson.toJson(req);
        assertTrue(json.contains("\"restaurantId\":1"));
        assertTrue(json.contains("\"paymentMethod\":\"ZaloPay\""));
        assertTrue(json.contains("\"name\":\"12 Nguyễn Văn Bảo, Gò Vấp\""));
        assertTrue(json.contains("\"foodItemId\":1"));
    }

    @Test
    public void testCreateZaloPayDtoSerialization() {
        Gson gson = new Gson();
        CreateZaloPayRequestDto req = new CreateZaloPayRequestDto(123L);
        String json = gson.toJson(req);
        assertTrue(json.contains("\"shippingInfoId\":123"));

        String respJson = "{\"shippingInfoId\":123,\"appTransId\":\"261107_123_001\",\"amount\":45000.0,\"zpTransToken\":\"token_sample\",\"orderUrl\":\"https://sb-gateway.zalopay.vn/pay\"}";
        CreateZaloPayResponseDto resp = gson.fromJson(respJson, CreateZaloPayResponseDto.class);
        assertEquals(Long.valueOf(123), resp.shippingInfoId);
        assertEquals("261107_123_001", resp.appTransId);
        assertEquals("token_sample", resp.zpTransToken);
        assertEquals("https://sb-gateway.zalopay.vn/pay", resp.orderUrl);
    }
}
