(() => {
	"use strict";

	document.querySelectorAll("[data-cart-step]").forEach(button => {
		button.addEventListener("click", () => {
			const group = button.closest(".input-group");
			const input = group?.querySelector("input[name='quantity']");
			if (!input) {
				return;
			}
			const step = Number(button.dataset.cartStep || "0");
			const current = Number.parseInt(input.value, 10);
			const min = Number.parseInt(input.min || "1", 10);
			const next = (Number.isNaN(current) ? min : current) + step;
			input.value = String(Math.max(min, next));
		});
	});

	const radios = Array.from(document.querySelectorAll("input[data-payment-tab]"));
	const panes = Array.from(document.querySelectorAll("[data-payment-pane]"));

	function syncPaymentPanes() {
		const selected = radios.find(radio => radio.checked)?.dataset.paymentTab || "CASH";
		panes.forEach(pane => {
			const isActive = pane.dataset.paymentPane === selected;
			pane.classList.toggle("d-none", !isActive);
			pane.querySelectorAll("input, select, textarea").forEach(field => {
				field.disabled = !isActive;
			});
		});
	}

	if (radios.length > 0 && panes.length > 0) {
		radios.forEach(radio => radio.addEventListener("change", syncPaymentPanes));
		syncPaymentPanes();
	}

	const cashInput = document.getElementById("cashReceived");
	const cashChangePreview = document.getElementById("cashChangePreview");
	const payableDisplay = document.getElementById("payableTotalDisplay");
	const payableTotal = Number.parseInt(payableDisplay?.dataset.payableTotal || "0", 10);

	function formatVnd(amount) {
		return `${Math.round(amount).toLocaleString("vi-VN")} ₫`;
	}

	function updateCashChange() {
		if (!cashInput || !cashChangePreview) {
			return;
		}
		const received = Number.parseInt(cashInput.value, 10);
		if (Number.isNaN(received) || received < payableTotal) {
			const missing = Number.isNaN(received) ? payableTotal : payableTotal - received;
			cashChangePreview.textContent = `Còn thiếu ${formatVnd(missing)}`;
			cashChangePreview.classList.remove("text-dark", "text-success");
			cashChangePreview.classList.add("text-danger");
			return;
		}
		cashChangePreview.textContent = formatVnd(received - payableTotal);
		cashChangePreview.classList.remove("text-danger");
		cashChangePreview.classList.add("text-success");
	}

	if (cashInput) {
		cashInput.addEventListener("input", updateCashChange);
		updateCashChange();
	}

	const qrSvg = document.getElementById("qrCodeSvg");
	if (qrSvg) {
		renderDeterministicQr(qrSvg, qrSvg.dataset.qrPayload || "BONSAICARE");
	}

	function hashString(input, seed) {
		let hash = seed >>> 0;
		for (let i = 0; i < input.length; i++) {
			hash ^= input.charCodeAt(i);
			hash = Math.imul(hash, 16777619) >>> 0;
		}
		return hash >>> 0;
	}

	function isFinderModule(row, col, originRow, originCol) {
		const dr = row - originRow;
		const dc = col - originCol;
		if (dr < 0 || dr > 6 || dc < 0 || dc > 6) {
			return null;
		}
		if (dr === 0 || dr === 6 || dc === 0 || dc === 6) {
			return true;
		}
		if (dr >= 2 && dr <= 4 && dc >= 2 && dc <= 4) {
			return true;
		}
		return false;
	}

	function isSeparator(row, col) {
		const topLeft = row <= 7 && col <= 7 && (row === 7 || col === 7);
		const topRight = row <= 7 && col >= 13 && (row === 7 || col === 13);
		const bottomLeft = row >= 13 && col <= 7 && (row === 13 || col === 7);
		return topLeft || topRight || bottomLeft;
	}

	function renderDeterministicQr(svgElement, payload) {
		const size = 21;
		const svgNs = "http://www.w3.org/2000/svg";
		svgElement.replaceChildren();

		const bg = document.createElementNS(svgNs, "rect");
		bg.setAttribute("width", String(size));
		bg.setAttribute("height", String(size));
		bg.setAttribute("fill", "#ffffff");
		svgElement.appendChild(bg);

		for (let row = 0; row < size; row++) {
			for (let col = 0; col < size; col++) {
				let dark = false;
				const finder = isFinderModule(row, col, 0, 0)
					?? isFinderModule(row, col, 0, 14)
					?? isFinderModule(row, col, 14, 0);

				if (finder !== null) {
					dark = finder;
				} else if (isSeparator(row, col)) {
					dark = false;
				} else if (row === 6 || col === 6) {
					dark = (row + col) % 2 === 0;
				} else {
					const h = hashString(`${payload}:${row}:${col}`, 2166136261);
					dark = (h & 1) === 1;
				}

				if (dark) {
					const rect = document.createElementNS(svgNs, "rect");
					rect.setAttribute("x", String(col));
					rect.setAttribute("y", String(row));
					rect.setAttribute("width", "1");
					rect.setAttribute("height", "1");
					rect.setAttribute("fill", "#1e3323");
					svgElement.appendChild(rect);
				}
			}
		}
	}
})();
