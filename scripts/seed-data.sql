-- Manuel test senaryoları için ek seed verisi
-- docker exec -it datasync-postgres psql -U postgres -d ecommerce -f /scripts/seed-data.sql

-- Senaryo 1: INSERT testi
INSERT INTO products (name, description, price, stock, category_id)
VALUES ('Senaryo Test Ürünü', 'CDC INSERT testi için', 299.99, 50, 1);

-- Senaryo 5: Schema evolution testi — yeni kolon ekle
-- ALTER TABLE products ADD COLUMN brand VARCHAR(100);
-- UPDATE products SET brand = 'Nike' WHERE category_id = 3;
