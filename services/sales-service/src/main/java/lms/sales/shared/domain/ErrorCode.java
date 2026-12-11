package lms.sales.shared.domain;

/** Mã lỗi nghiệp vụ của sales-service kèm HTTP status gợi ý (adapter web ánh xạ, domain không phụ thuộc HTTP). */
public enum ErrorCode {
    ORDER_NOT_FOUND(404),
    STOCK_ITEM_NOT_FOUND(404),
    SUPPLIER_NOT_FOUND(404),
    RECEIPT_NOT_FOUND(404),
    RETURN_NOT_FOUND(404),
    REFUND_NOT_FOUND(404),
    SHOP_CONTACT_NOT_FOUND(404),
    SHOP_CONTACT_STATE_CONFLICT(409),
    SHOP_CONTACT_LIMIT_EXCEEDED(429),
    BANNER_NOT_FOUND(404),
    BANNER_VERSION_CONFLICT(409),
    BANNER_LIMIT_EXCEEDED(409),
    INVALID_BANNER(400),
    CONSENT_REQUIRED(400),
    USER_REQUIRED(401),
    INSUFFICIENT_STOCK(409),
    TITLE_NOT_AVAILABLE(409),
    STOCK_ITEM_EXISTS(409),
    SKU_EXISTS(409),
    STOCK_ITEM_NOT_REGISTERED(409),
    SUPPLIER_EXISTS(409),
    ORDER_STATE_CONFLICT(409),
    RECEIPT_STATE_CONFLICT(409),
    RETURN_WINDOW_EXPIRED(409),
    RETURN_QUANTITY_EXCEEDED(409),
    ORDER_NOT_PAID(409),
    CLIENT_REQUEST_CONFLICT(409),
    /** Cùng clientRequestId nhưng nội dung đơn khác (docs/security/ORDER_ABUSE_AUDIT.md, A5). */
    IDEMPOTENCY_KEY_REUSED(422),
    /** Vượt trần chống lạm dụng đặt hàng (số đơn chờ, số đơn/ngày, số lượng). */
    ORDER_LIMIT_EXCEEDED(429),
    /** Đặt đơn quá nhanh (giới hạn tốc độ theo khách hoặc tenant). */
    ORDER_RATE_LIMITED(429),
    SETTINGS_VERSION_CONFLICT(409),
    DISCOUNT_NOT_ALLOWED(400),
    DISCOUNT_EXCEEDS_AMOUNT(400),
    REASON_REQUIRED(400),
    LATE_REASON_REQUIRED(400),
    INVALID_SETTINGS(400),
    INVALID_QUANTITY(400),
    INVALID_PRICE(400),
    INVALID_REQUEST(400),
    INVALID_RANGE(400),
    RANGE_TOO_LARGE(400),
    PAYMENT_INTENT_NOT_FOUND(404),
    PAYMENT_INTENT_EXPIRED(409),
    PAYMENT_INTENT_CANCELLED(409),
    PAYMENT_INTENT_STATE_CONFLICT(409),
    PAYMENT_AMOUNT_MISMATCH(400),
    PAYMENT_DUPLICATE_TRANSACTION(409),
    PAYMENT_NOT_ENABLED(400),
    PAYMENT_SANDBOX_DISABLED(404),
    PAYMENT_NOT_MANUAL(409),
    PAYMENT_NOT_SIMULATED(409),
    PAYMENT_GATEWAY_ERROR(502),
    INVALID_WEBHOOK_SIGNATURE(401),
    CATALOG_UNAVAILABLE(503),
    // ===== ADR-0030 gói A: hóa đơn =====
    INVOICE_NOT_FOUND(404),
    /** Đơn chưa COMPLETED + PAID. */
    ORDER_NOT_INVOICEABLE(409),
    INVOICE_ALREADY_EXISTS(409),
    INVOICE_STATE_CONFLICT(409),
    /** Hóa đơn gốc đã có điều chỉnh nên không thay thế được. */
    INVOICE_HAS_ADJUSTMENTS(409),
    /** Chưa cấu hình tên pháp lý/MST người bán. */
    INVOICE_SETTINGS_INCOMPLETE(409),
    INVALID_TAX_CODE(400),
    CANCEL_REASON_REQUIRED(400),
    // ===== ADR-0030 gói B: chốt ca thu ngân =====
    REOPEN_REASON_REQUIRED(400);

    private final int httpStatus;

    ErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    public int httpStatus() {
        return httpStatus;
    }
}
