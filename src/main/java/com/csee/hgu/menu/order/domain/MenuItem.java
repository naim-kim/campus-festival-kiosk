package com.csee.hgu.menu.order.domain;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** The booth menu. Orders are priced from here; menu.html only displays its own copy. */
public enum MenuItem {
    SET_BASIC("set_basic", "기본 세트", 5000, options(500)),
    SET_BIG("set_big", "빅 세트", 6500, options(1000)),
    JEON_BASIC("jeon_basic", "기본 (미니전2)", 3500, options(500)),
    JEON_BIG("jeon_big", "빅사이즈 (큰전1)", 5000, options(1000)),
    ADE_GREEN("ade_green", "청포도 에이드", 1800, Collections.emptyMap()),
    ADE_GRAPEFRUIT("ade_grapefruit", "자몽 에이드", 1800, Collections.emptyMap()),
    // test item behind the menu page's easter egg
    EASTER_EGG("easter_0won", "테스트 (0원)", 0, Collections.emptyMap());

    public final String code;
    public final String displayName;
    public final int price;
    private final Map<String, Integer> optionPrices;

    MenuItem(String code, String displayName, int price, Map<String, Integer> optionPrices) {
        this.code = code;
        this.displayName = displayName;
        this.price = price;
        this.optionPrices = optionPrices;
    }

    public static Optional<MenuItem> findByCode(String code) {
        for (MenuItem m : values()) {
            if (m.code.equals(code)) return Optional.of(m);
        }
        return Optional.empty();
    }

    /** Price of a flavour or topping on this item; empty if the item does not offer it. */
    public Optional<Integer> optionPrice(String name) {
        return Optional.ofNullable(optionPrices.get(name));
    }

    /** Sets come with one ade; no other item takes an ade choice. */
    public boolean allowsAde(String name) {
        return (this == SET_BASIC || this == SET_BIG)
                && (ADE_GREEN.displayName.equals(name) || ADE_GRAPEFRUIT.displayName.equals(name));
    }

    private static Map<String, Integer> options(int flavorPrice) {
        Map<String, Integer> m = new HashMap<>();
        m.put("치즈맛", flavorPrice);
        m.put("허니버터맛", flavorPrice);
        m.put("연유", 500);
        m.put("까르보불닭", 500);
        return m;
    }
}
