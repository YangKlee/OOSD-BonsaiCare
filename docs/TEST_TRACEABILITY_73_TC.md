# Truy vết 73 kịch bản TC

Nguồn danh sách chuẩn là bảng TC trong `docs/index/ids.md`, sinh từ T01–T03. `TestTraceabilityAuditTest` kiểm tra danh sách có đủ 73 mã và xác nhận mỗi mã nằm trong test source hoặc tên một test method chuyên biệt (`tcPrdNN`, `tcPayNN`, v.v.). Các test tích hợp được chạy bởi Failsafe; test đơn vị chạy bởi Surefire.

| Nhóm | Mã | Test method / class |
|---|---|---|
| PRD | `TC-PRD-01..12` | `ProductManagementIntegrationTest`, `CatalogSearchIntegrationTest`, `ProductLifecycleWebTests` |
| INV | `TC-INV-01..07` | `InventoryQueryWebTests`, `InventoryRestockIntegrationTest` |
| SAL | `TC-SAL-01..10` | `CartIntegrationTest`, `SalesCheckoutIntegrationTest` |
| VCH | `TC-VCH-01..11` | `PricingPipelineTest`, `CartIntegrationTest`, `VoucherManagementIntegrationTest`, `SalesCheckoutIntegrationTest` |
| PAY | `TC-PAY-01..06` | `PaymentProcessorTest`, `SalesCheckoutIntegrationTest` |
| AUT | `TC-AUT-01..12` | `AuthAndSecurityIntegrationTest`, `SecurityMatrixIntegrationTest` |
| ORD | `TC-ORD-01..08` | `OrderListIntegrationTest`, `OrderDetailIntegrationTest`, `SecurityMatrixIntegrationTest` |
| NFR | `TC-NFR-01..07` | `MasterLayoutWebTests`, `SalesCheckoutIntegrationTest`, `SecurityMatrixIntegrationTest`, `PersistenceAndSeedIntegrationTest`, `TestTraceabilityAuditTest` |

## Giới hạn kiểm chứng

Audit xác nhận liên kết ID tới test source và tên method. Nó không phân tích ngữ nghĩa assertion để chứng minh một test thực thi mọi chi tiết trong kịch bản. `TC-NFR-06` trong T03 vẫn là nghiệm thu thủ công clone sạch với JDK 25; test tự động chỉ xác nhận README ghi hướng dẫn JDK 25 và lệnh chạy. Cần thực hiện bước clone sạch riêng khi nghiệm thu triển khai.

Chạy `.\mvnw.cmd verify` để chạy Surefire, Failsafe, audit truy vết và JaCoCo.
