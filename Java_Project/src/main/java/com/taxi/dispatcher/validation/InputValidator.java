package com.taxi.dispatcher.validation;

import com.taxi.dispatcher.exception.ValidationException;
import com.taxi.dispatcher.model.OrderSortOption;
import com.taxi.dispatcher.model.OrderStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.regex.Pattern;

public class InputValidator {
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+\\d{11,15}$");
    private static final Pattern LICENSE_PLATE_PATTERN =
            Pattern.compile("^[A-Za-zА-Яа-яЁё0-9][A-Za-zА-Яа-яЁё0-9\\- ]{3,10}[A-Za-zА-Яа-яЁё0-9]$");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("99999999.99");
    private static final DateTimeFormatter ISO_DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter SPACE_DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    public String validateRequiredText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("Поле \"" + fieldName + "\" обязательно для заполнения.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(
                    "Поле \"" + fieldName + "\" не должно превышать " + maxLength + " символов."
            );
        }
        return trimmed;
    }

    public String validateOptionalText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(
                    "Поле \"" + fieldName + "\" не должно превышать " + maxLength + " символов."
            );
        }
        return trimmed;
    }

    public String validatePhone(String value) {
        String trimmed = validateRequiredText(value, "Телефон", 20);
        if (!PHONE_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(
                    "Некорректный формат телефона. Ожидается формат + и от 11 до 15 цифр (например, +79161234567)."
            );
        }
        return trimmed;
    }

    public String validateLicensePlate(String value) {
        String trimmed = validateRequiredText(value, "Госномер", 12).toUpperCase(Locale.ROOT);
        if (trimmed.length() < 5 || !LICENSE_PLATE_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(
                    "Некорректный госномер. Допустимы буквы, цифры, пробел и дефис, длина от 5 до 12 символов."
            );
        }
        return trimmed;
    }

    public BigDecimal parsePositiveAmount(String value, String fieldName) {
        BigDecimal amount = parseAmount(value, fieldName);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Поле \"" + fieldName + "\" должно быть больше нуля.");
        }
        return amount;
    }

    public BigDecimal parseNonNegativeAmount(String value, String fieldName) {
        BigDecimal amount = parseAmount(value, fieldName);
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("Поле \"" + fieldName + "\" не может быть отрицательным.");
        }
        return amount;
    }

    public int parsePositiveId(String value, String fieldName) {
        String trimmed = validateRequiredText(value, fieldName, 10);
        int id;
        try {
            id = Integer.parseInt(trimmed);
        } catch (NumberFormatException ex) {
            throw new ValidationException("Поле \"" + fieldName + "\" должно быть целым положительным числом.");
        }
        if (id <= 0) {
            throw new ValidationException("Поле \"" + fieldName + "\" должно быть больше нуля.");
        }
        return id;
    }

    public Integer parseOptionalId(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return parsePositiveId(value, fieldName);
    }

    public OrderStatus parseOrderStatus(String value) {
        String trimmed = validateRequiredText(value, "Статус", 20);
        try {
            return OrderStatus.valueOf(trimmed);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Указан недопустимый статус заказа: \"" + trimmed + "\".");
        }
    }

    public OrderStatus parseOptionalOrderStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return parseOrderStatus(value);
    }

    public OrderSortOption parseSortOption(String value) {
        if (value == null || value.isBlank()) {
            return OrderSortOption.CREATED_AT_DESC;
        }
        String trimmed = value.trim();
        try {
            return OrderSortOption.valueOf(trimmed);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Указан недопустимый вариант сортировки: \"" + trimmed + "\".");
        }
    }

    public boolean parseBoolean(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("Поле \"" + fieldName + "\" обязательно для заполнения.");
        }
        String trimmed = value.trim().toLowerCase(Locale.ROOT);
        if ("true".equals(trimmed)) {
            return true;
        }
        if ("false".equals(trimmed)) {
            return false;
        }
        throw new ValidationException("Поле \"" + fieldName + "\" должно иметь значение true или false.");
    }

    public LocalDateTime parseDateTime(String value, String fieldName) {
        String trimmed = validateRequiredText(value, fieldName, 16);
        try {
            return LocalDateTime.parse(trimmed, ISO_DATE_TIME_FORMATTER);
        } catch (DateTimeParseException firstEx) {
            try {
                return LocalDateTime.parse(trimmed, SPACE_DATE_TIME_FORMATTER);
            } catch (DateTimeParseException secondEx) {
                throw new ValidationException(
                        "Некорректное значение поля \"" + fieldName
                                + "\". Используйте формат ГГГГ-ММ-ДД ЧЧ:ММ или ГГГГ-ММ-ДДTЧЧ:ММ."
                );
            }
        }
    }

    public LocalDate parseOptionalDate(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        try {
            return LocalDate.parse(trimmed, DATE_FORMATTER);
        } catch (DateTimeParseException ex) {
            throw new ValidationException(
                    "Некорректное значение поля \"" + fieldName + "\". Используйте формат ГГГГ-ММ-ДД."
            );
        }
    }

    public void validateDateRange(LocalDate dateFrom, LocalDate dateTo) {
        if (dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo)) {
            throw new ValidationException("Дата начала периода не может быть позже даты окончания.");
        }
    }

    private BigDecimal parseAmount(String value, String fieldName) {
        String trimmed = validateRequiredText(value, fieldName, 20).replace(',', '.');
        BigDecimal amount;
        try {
            amount = new BigDecimal(trimmed);
        } catch (NumberFormatException ex) {
            throw new ValidationException(
                    "Поле \"" + fieldName + "\" должно быть корректным числом (например, 350.50)."
            );
        }
        if (amount.scale() > 2) {
            throw new ValidationException(
                    "Поле \"" + fieldName + "\" не должно содержать более двух знаков после запятой."
            );
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new ValidationException(
                    "Поле \"" + fieldName + "\" превышает максимально допустимое значение 99999999.99."
            );
        }
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }
}
