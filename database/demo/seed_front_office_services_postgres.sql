-- Dữ liệu demo FO04 cho database PostgreSQL đã tồn tại trước khi thêm seed dịch vụ.
-- Chạy lại an toàn: chỉ thêm danh mục/dịch vụ còn thiếu ở ba chi nhánh mẫu.
BEGIN;

INSERT INTO service_categories (category_name)
SELECT 'Đồ uống minibar'
WHERE NOT EXISTS (SELECT 1 FROM service_categories WHERE category_name = 'Đồ uống minibar');

INSERT INTO service_categories (category_name)
SELECT 'Giặt ủi'
WHERE NOT EXISTS (SELECT 1 FROM service_categories WHERE category_name = 'Giặt ủi');

WITH demo_services(service_code, service_name, unit, unit_price, category_name) AS (
    VALUES
        ('COCA', 'Coca-cola', 'lon', 35000.00, 'Đồ uống minibar'),
        ('WATER', 'Nước suối', 'chai', 20000.00, 'Đồ uống minibar'),
        ('LAUNDRY', 'Giặt ủi', 'lần', 80000.00, 'Giặt ủi')
)
INSERT INTO hotel_services (branch_id, category_id, service_code, service_name, unit, unit_price, is_active)
SELECT b.id, c.id, d.service_code, d.service_name, d.unit, d.unit_price, TRUE
FROM hotel_branches b
CROSS JOIN demo_services d
JOIN LATERAL (
    SELECT id FROM service_categories
    WHERE category_name = d.category_name
    ORDER BY id LIMIT 1
) c ON TRUE
WHERE b.branch_code IN ('CN-HANOI', 'CN-DANANG', 'CN-SAIGON')
  AND NOT EXISTS (
      SELECT 1 FROM hotel_services s
      WHERE s.branch_id = b.id AND s.service_code = d.service_code
  );

COMMIT;
