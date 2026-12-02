-- Đơn CONFIRMED có cọc cho FO03 trên PostgreSQL đã có dữ liệu từ trước.
-- Chỉ tạo nếu phòng 201 sạch, còn trống và mã demo chưa tồn tại.
BEGIN;

INSERT INTO bookings (
    created_at, booking_code, branch_id, customer_id, created_by_staff_id,
    booking_channel, check_in_date, check_out_date, total_amount, deposit_amount, status
)
SELECT CURRENT_TIMESTAMP, 'BK-DEMO-CHECKIN', branch.id, customer.id, staff.id,
       'DIRECT', CURRENT_DATE, CURRENT_DATE + 2,
       room_type.base_price * 2, room_type.base_price, 'CONFIRMED'
FROM hotel_branches branch
JOIN rooms room ON room.branch_id = branch.id AND room.room_number = '201'
JOIN room_types room_type ON room_type.id = room.room_type_id
JOIN customers customer ON customer.identity_card = '079200000456'
JOIN accounts staff ON staff.username = 'reception_hn' AND staff.branch_id = branch.id
WHERE branch.branch_code = 'CN-HANOI'
  AND room.status = 'AVAILABLE' AND room.cleaning_status = 'CLEAN'
  AND NOT EXISTS (SELECT 1 FROM bookings WHERE booking_code = 'BK-DEMO-CHECKIN')
  AND NOT EXISTS (
      SELECT 1 FROM booking_details detail JOIN bookings existing ON existing.id = detail.booking_id
      WHERE detail.room_id = room.id AND existing.status IN ('CONFIRMED', 'CHECKED_IN')
        AND existing.check_in_date < CURRENT_DATE + 2
        AND existing.check_out_date > CURRENT_DATE
  );

INSERT INTO booking_details (booking_id, room_id, price_per_night, num_guests, status)
SELECT booking.id, room.id, room_type.base_price, 1, 'BOOKED'
FROM bookings booking
JOIN rooms room ON room.branch_id = booking.branch_id AND room.room_number = '201'
JOIN room_types room_type ON room_type.id = room.room_type_id
WHERE booking.booking_code = 'BK-DEMO-CHECKIN' AND booking.status = 'CONFIRMED'
  AND NOT EXISTS (SELECT 1 FROM booking_details detail WHERE detail.booking_id = booking.id);

UPDATE rooms room SET status = 'RESERVED'
FROM booking_details detail JOIN bookings booking ON booking.id = detail.booking_id
WHERE detail.room_id = room.id AND booking.booking_code = 'BK-DEMO-CHECKIN'
  AND booking.status = 'CONFIRMED' AND room.status = 'AVAILABLE';

INSERT INTO invoices (
    invoice_number, booking_id, room_charge, service_charge,
    deposit_deducted, total_amount, remaining_amount, status
)
SELECT 'INV-BK-DEMO-CHECKIN', booking.id, booking.total_amount, 0,
       booking.deposit_amount, booking.total_amount,
       booking.total_amount - booking.deposit_amount, 'PARTIALLY_PAID'
FROM bookings booking
WHERE booking.booking_code = 'BK-DEMO-CHECKIN'
  AND NOT EXISTS (SELECT 1 FROM invoices invoice WHERE invoice.booking_id = booking.id);

INSERT INTO payments (
    invoice_id, amount, payment_method, transaction_type,
    transaction_code, payment_status, received_by_staff_id
)
SELECT invoice.id, booking.deposit_amount, 'CASH', 'DEPOSIT',
       'SEED-BK-DEMO-CHECKIN', 'SUCCESS', booking.created_by_staff_id
FROM invoices invoice JOIN bookings booking ON booking.id = invoice.booking_id
WHERE booking.booking_code = 'BK-DEMO-CHECKIN'
  AND NOT EXISTS (
      SELECT 1 FROM payments payment
      WHERE payment.invoice_id = invoice.id AND payment.transaction_type = 'DEPOSIT'
  );

COMMIT;
