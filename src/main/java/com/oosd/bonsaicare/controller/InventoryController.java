package com.oosd.bonsaicare.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.oosd.bonsaicare.dto.InventoryStockFilter;
import com.oosd.bonsaicare.dto.InventoryStockView;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.service.InventoryService;

/**
 * Controller quản lý tồn kho và tra cứu lịch sử phiếu nhập bất biến (chỉ dành cho {@code MANAGER}).
 */
@Controller
@RequestMapping("/inventory")
@PreAuthorize("hasRole('MANAGER')")
public class InventoryController {

	private final InventoryService inventoryService;

	public InventoryController(InventoryService inventoryService) {
		this.inventoryService = inventoryService;
	}

	@GetMapping
	public String listInventory(
			@RequestParam(name = "filter", required = false, defaultValue = "all") String filter,
			@RequestParam(name = "keyword", required = false) String keyword,
			Model model) {
		String normalizedFilter = InventoryStockFilter.fromParam(filter).paramValue();
		String normalizedKeyword = InventoryService.normalizeKeyword(keyword);

		List<InventoryStockView> items = inventoryService.listInventory(normalizedFilter, normalizedKeyword);
		model.addAttribute("items", items);
		model.addAttribute("filter", normalizedFilter);
		model.addAttribute("keyword", normalizedKeyword);
		return "inventory/list";
	}

	@GetMapping("/receipts")
	public String receiptHistory(
			@RequestParam(name = "keyword", required = false) String keyword,
			Model model) {
		String normalizedKeyword = InventoryService.normalizeKeyword(keyword);

		List<StockReceipt> receipts = inventoryService.listReceipts(normalizedKeyword);
		model.addAttribute("receipts", receipts);
		model.addAttribute("keyword", normalizedKeyword);
		return "inventory/receipts";
	}

}
