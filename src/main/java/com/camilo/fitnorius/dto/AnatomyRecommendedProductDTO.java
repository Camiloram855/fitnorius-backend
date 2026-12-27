package com.camilo.fitnorius.dto;

import lombok.*;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnatomyRecommendedProductDTO {
    private Long id;
    private String name;
    private BigDecimal price;
    private BigDecimal oldPrice;
    private BigDecimal discount;
    private String imageUrl;
    private String categoryName;
    private boolean agotado;
    private String description;
}