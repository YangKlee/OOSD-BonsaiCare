const confirmStop = document.getElementById("confirmStop");
confirmStop?.addEventListener("show.bs.modal", event => {
	const trigger = event.relatedTarget;
	confirmStop.querySelector("#stopProduct").textContent = trigger.dataset.product;
	confirmStop.querySelector("button[type=submit]").setAttribute("form", trigger.form.id);
});

const quantity = document.getElementById("quantity");
if (quantity && !quantity.disabled) {
	const buttons = quantity.parentElement.querySelectorAll("[data-step]");
	function updateButtons() {
		for (const button of buttons) {
			button.disabled = button.dataset.step === "-1"
				? quantity.valueAsNumber <= Number(quantity.min)
				: quantity.valueAsNumber >= Number(quantity.max);
		}
	}
	for (const button of buttons) {
		button.addEventListener("click", () => {
			quantity.stepUp(Number(button.dataset.step));
			updateButtons();
		});
	}
	quantity.addEventListener("input", updateButtons);
	updateButtons();
}
