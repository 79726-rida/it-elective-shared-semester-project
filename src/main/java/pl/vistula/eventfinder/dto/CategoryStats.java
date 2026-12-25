package pl.vistula.eventfinder.dto;

import java.math.BigDecimal;

public interface CategoryStats {

    String getCategoryName();

    long getTotal();

    long getUpcoming();

    long getFree();

    BigDecimal getSharePercent();
}
