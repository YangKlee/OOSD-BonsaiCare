# Truy vết 73 kịch bản TC

Nguồn danh sách chuẩn là bảng TC trong `docs/index/ids.md`, sinh từ T01–T03. `TestTraceabilityAuditTest` kiểm tra danh sách có đủ 73 mã và xác nhận mỗi mã nằm trong test source hoặc tên một test method chuyên biệt (`tcPrdNN`, `tcPayNN`, v.v.). Các test tích hợp được chạy bởi Failsafe; test đơn vị chạy bởi Surefire.

Báo cáo nghiệm thu kiểm thử tổng thể chính thức (`D04`, `T8.1` / `TASK-76`) được tổng hợp tại [docs/reports/D04_bao_cao_nghiem_thu_kiem_thu.md](reports/D04_bao_cao_nghiem_thu_kiem_thu.md).

| Nhóm | Mã | Lớp kiểm thử liên kết chính (Unit / Web MVC / Integration) |
|---|---|---|
| PRD | `TC-PRD-01..12` | `ProductManagementIntegrationTest`, `CatalogSearchIntegrationTest`, `CatalogInventoryIntegrationTest`, `ProductServiceIntegrationTest`, `ProductLifecycleWebTests`, `ProductFormWebTests`, `CatalogWebTests`, `ProductServiceUnitTest`, `ProductServiceCrudTest`, `ProductLifecycleUnitTest`, `CatalogSearchUnitTest`, `ProductSearchUnitTest` |
| INV | `TC-INV-01..07` | `InventoryQueryWebTests`, `InventoryRestockIntegrationTest`, `CatalogInventoryIntegrationTest`, `InventoryQueryUnitTest`, `InventoryRestockUnitTest` |
| SAL | `TC-SAL-01..10` | `CartIntegrationTest`, `SalesCheckoutIntegrationTest`, `EndToEndSalesFlowIntegrationTest`, `ConcurrencyCheckoutRestockIntegrationTest`, `SnapshotAndPaymentSafetyIntegrationTest`, `CartCheckoutWebTests`, `CartServiceUnitTest`, `SalesServiceCheckoutUnitTest` |
| VCH | `TC-VCH-01..11` | `PricingCoreUnitTest`, `PricingPipelineTest`, `VoucherServiceUnitTest`, `CartIntegrationTest`, `VoucherManagementIntegrationTest`, `SalesCheckoutIntegrationTest`, `EndToEndSalesFlowIntegrationTest`, `SnapshotAndPaymentSafetyIntegrationTest` |
| PAY | `TC-PAY-01..06` | `PaymentProcessorTest`, `SalesCheckoutIntegrationTest`, `EndToEndSalesFlowIntegrationTest`, `SnapshotAndPaymentSafetyIntegrationTest` |
| AUT | `TC-AUT-01..12` | `AuthAndSecurityIntegrationTest`, `SecurityMatrixIntegrationTest`, `NfrAuthorizationAuditIntegrationTest`, `SecurityConfigTest`, `AuthControllerTest`, `GlobalExceptionHandlerTest` |
| ORD | `TC-ORD-01..08` | `OrderListIntegrationTest`, `OrderDetailIntegrationTest`, `SecurityMatrixIntegrationTest`, `OrderListWebTests`, `OrderQueryListUnitTest`, `OrderQueryDetailUnitTest` |
| NFR | `TC-NFR-01..07` | `MasterLayoutWebTests`, `NfrUsabilityWebTests`, `SalesCheckoutIntegrationTest`, `NfrSecurityPciIntegrationTest`, `SecurityMatrixIntegrationTest`, `NfrAuthorizationAuditIntegrationTest`, `PersistenceAndSeedIntegrationTest`, `NfrPersistenceRestartIntegrationTest`, `NfrProfileConfigurationTest`, `DataInitializerIntegrationTest`, `NfrArchitectureAuditTest`, `TestTraceabilityAuditTest` |

## Ghi nhận giới hạn kiểm chứng & Kết quả nghiệm thu thủ công

- Audit tự động `TestTraceabilityAuditTest` xác nhận liên kết ID tới test source và tên method; việc xác nhận kết quả thực thi, ngữ nghĩa assertion và độ phủ được tổng hợp đầy đủ tại [D04_bao_cao_nghiem_thu_kiem_thu.md](reports/D04_bao_cao_nghiem_thu_kiem_thu.md).
- `TC-NFR-06` (clone sạch JDK 25 chạy `.\mvnw.cmd spring-boot:run` không sửa mã) **đã hoàn tất diễn tập thực tế** tại [tasks/TASK-77/verification-report.md](../tasks/TASK-77/verification-report.md).
- `TC-NFR-04` đạt toàn bộ H2 file restart 2 chu kỳ, cấu hình profile `mysql` và tương thích `MODE=MySQL;DATABASE_TO_LOWER=TRUE`; ghi nhận ngoại lệ môi trường được chấp nhận do máy cục bộ/CI chưa cài sẵn tiến trình MySQL 8+ cổng `3306` (xem hướng dẫn chạy thật tại [README.md §7.3](../README.md)).

Chạy `.\mvnw.cmd -B verify` để chạy trọn bộ Surefire, Failsafe, audit truy vết và cổng kiểm tra độ phủ JaCoCo `>= 75%` tầng `service/`.
