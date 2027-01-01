package com.oosd.bonsaicare.service.payment;

import java.util.UUID;

import javax.money.MonetaryAmount;

public interface QrPreviewGenerator {
	QrPaymentPreview generatePreview(MonetaryAmount totalAmount, String qrTransferReference);

	default QrPaymentPreview generatePreview(MonetaryAmount totalAmount) {
		return generatePreview(totalAmount, UUID.randomUUID().toString());
	}
}
