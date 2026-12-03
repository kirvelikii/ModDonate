package ru.mirea.moddonate.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class ModificationDto {

    @NotBlank(message = "Введите название модификации")
    @Size(max = 150)
    private String title;

    @NotBlank(message = "Введите описание")
    @Size(max = 5000)
    private String description;

    @NotNull(message = "Выберите игру")
    private Long gameId;

    @NotNull(message = "Укажите цель сбора")
    @DecimalMin(value = "1.00",
            message = "Минимальная цель — 1 рубль")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal goalAmount;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getGameId() {
        return gameId;
    }

    public void setGameId(Long gameId) {
        this.gameId = gameId;
    }

    public BigDecimal getGoalAmount() {
        return goalAmount;
    }

    public void setGoalAmount(BigDecimal goalAmount) {
        this.goalAmount = goalAmount;
    }
}