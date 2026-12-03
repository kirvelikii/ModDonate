package ru.mirea.moddonate.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class DonationDto {
    @NotNull(message = "Укажите сумму пожертвования")
    @DecimalMin(value = "1.00", message = "Минимальная сумма — 1 рубль")
    @Digits(integer = 10, fraction = 2, message = "Некорректная сумма")
    private BigDecimal amount;

    @Size(max = 500, message = "Комментарий не должен превышать 500 символов")
    private String message;

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
