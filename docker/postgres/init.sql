-- =============================================================================
-- DataSync — PostgreSQL Initialization Script
-- WAL level=logical docker-compose command ile ayarlandığından burada tekrar
-- gerekmez. Debezium kullanıcısı, publication ve replication slot burada kurulur.
-- =============================================================================

-- ─── Debezium kullanıcısı ────────────────────────────────────────────────────
-- REPLICATION rolü: WAL'ı okuma yetkisi verir
-- LOGIN: bağlantı açabilmesi için
CREATE USER debezium_user WITH
    REPLICATION
    LOGIN
    PASSWORD 'debezium_pass';

GRANT CONNECT ON DATABASE ecommerce TO debezium_user;
GRANT USAGE ON SCHEMA public TO debezium_user;

-- Mevcut ve gelecekteki tablolara SELECT yetkisi
GRANT SELECT ON ALL TABLES IN SCHEMA public TO debezium_user;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT ON TABLES TO debezium_user;

-- ─── Tablolar ────────────────────────────────────────────────────────────────

CREATE TABLE categories (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ  DEFAULT now()
);

CREATE TABLE products (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    description TEXT,
    price       DECIMAL(10, 2) NOT NULL,
    stock       INTEGER       NOT NULL DEFAULT 0,
    category_id BIGINT        REFERENCES categories(id),
    is_active   BOOLEAN       DEFAULT TRUE,
    created_at  TIMESTAMPTZ   DEFAULT now(),
    updated_at  TIMESTAMPTZ   DEFAULT now()
);

-- updated_at otomatik güncelleme trigger'ı
CREATE OR REPLACE FUNCTION update_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER products_updated_at
    BEFORE UPDATE ON products
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- ─── REPLICA IDENTITY ────────────────────────────────────────────────────────
-- Varsayılan (DEFAULT): UPDATE/DELETE'de sadece PK loglanır.
-- FULL: tüm kolonlar loglanır → Debezium'un "before" payload'ını doldurabilmesi
-- ve UPDATE'lerde eski değerleri görebilmek için zorunlu.
ALTER TABLE products   REPLICA IDENTITY FULL;
ALTER TABLE categories REPLICA IDENTITY FULL;

-- ─── Debezium Publication ────────────────────────────────────────────────────
-- pgoutput plugin'i bu publication'ı okur.
-- FOR TABLE ile sadece ilgili tablolar izlenir (güvenli kapsam).
CREATE PUBLICATION debezium_publication
    FOR TABLE products, categories;

-- ─── İndeksler (arama performansı) ──────────────────────────────────────────
CREATE INDEX idx_products_category_id ON products(category_id);
CREATE INDEX idx_products_is_active   ON products(is_active);
CREATE INDEX idx_products_updated_at  ON products(updated_at DESC);

-- ─── Seed Verisi ─────────────────────────────────────────────────────────────
INSERT INTO categories (name) VALUES
    ('Elektronik'),
    ('Giyim'),
    ('Spor'),
    ('Ev & Yaşam'),
    ('Kitap');

INSERT INTO products (name, description, price, stock, category_id) VALUES
    ('iPhone 15 Pro', 'Apple''ın en yeni amiral gemisi akıllı telefonu', 54999.00, 25, 1),
    ('Samsung Galaxy S24', '6.2 inç AMOLED ekran, 50MP kamera', 42999.00, 40, 1),
    ('Nike Air Max 270', 'Maksimum konfor için Air yastıklama teknolojisi', 3299.00, 120, 3),
    ('Adidas Ultraboost 22', 'Koşu ayakkabısı, Boost taban teknolojisi', 4199.00, 85, 3),
    ('Levi''s 501 Kot Pantolon', 'Klasik düz kesim denim pantolon', 1499.00, 200, 2),
    ('MacBook Pro M3', '14 inç Retina ekran, Apple M3 çip', 89999.00, 15, 1),
    ('Yoga Matı', 'Kaymaz yüzey, 6mm kalınlık, çevre dostu NBR', 249.00, 300, 3),
    ('Kahve Makinesi', 'Tam otomatik espresso makinesi, entegre öğütücü', 12999.00, 30, 4),
    ('Dune - Frank Herbert', 'Bilim kurgu klasiği, Türkçe çeviri', 89.00, 500, 5),
    ('Wireless Kulaklık', 'ANC özellikli, 30 saat pil ömrü', 2499.00, 60, 1);
