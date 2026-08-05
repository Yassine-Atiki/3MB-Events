-- Realign ticket_types.quantity_sold with active registrations that hold capacity.
-- Drift could occur when cancellations did not release reserved seats, or when
-- payment confirmation double-incremented quantity_sold.
UPDATE ticket_types tt
SET quantity_sold = COALESCE((
    SELECT SUM(r.quantity)
    FROM registrations r
    WHERE r.ticket_type_id = tt.id
      AND r.status IN ('PENDING', 'CONFIRMED', 'ATTENDED')
), 0);
