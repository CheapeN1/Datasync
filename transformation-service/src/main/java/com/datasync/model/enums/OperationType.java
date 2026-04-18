package com.datasync.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Debezium "op" alanından eşlenen CDC operasyon türleri.
 * Strategy pattern'de her tür için farklı dönüşüm mantığı uygulanır.
 */
public enum OperationType {

    CREATE("c"),
    UPDATE("u"),
    DELETE("d"),
    SNAPSHOT("r");  // initial snapshot okumalarında gelir

    private final String debeziumCode;

    OperationType(String debeziumCode) {
        this.debeziumCode = debeziumCode;
    }

    @JsonValue
    public String getDebeziumCode() {
        return debeziumCode;
    }

    @JsonCreator
    public static OperationType fromDebeziumCode(String code) {
        if (code == null) return SNAPSHOT;
        for (OperationType type : values()) {
            if (type.debeziumCode.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Bilinmeyen Debezium op kodu: " + code);
    }

    public boolean isDeleteOperation() {
        return this == DELETE;
    }

    public boolean isWriteOperation() {
        return this == CREATE || this == UPDATE || this == SNAPSHOT;
    }
}
