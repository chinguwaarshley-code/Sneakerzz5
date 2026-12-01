CREATE DATABASE IF NOT EXISTS shoe_store;
USE shoe_store;

CREATE TABLE IF NOT EXISTS shoes (
    id INT AUTO_INCREMENT PRIMARY KEY,
    sku VARCHAR(50) NOT NULL UNIQUE,
    model_name VARCHAR(150) NOT NULL,
    brand VARCHAR(100) NOT NULL,
    category VARCHAR(100) NOT NULL,
    colorway VARCHAR(120) NOT NULL,
    primary_color VARCHAR(60) NOT NULL,
    size_range VARCHAR(50) NOT NULL,
    available_sizes VARCHAR(150) NOT NULL,
    material VARCHAR(120) NOT NULL,
    price_usd DECIMAL(10, 2) NOT NULL,
    stock_quantity INT NOT NULL DEFAULT 0,
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    image_url LONGTEXT NOT NULL,
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS customers (
    id INT AUTO_INCREMENT PRIMARY KEY,
    customer_code VARCHAR(30) UNIQUE,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    id_number VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(150) NOT NULL UNIQUE,
    phone_number VARCHAR(30),
    password_hash VARCHAR(255),
    sex ENUM('Male', 'Female', 'Other', 'Prefer not to say') NOT NULL,
    date_of_birth DATE NOT NULL,
    location VARCHAR(150),
    address_line VARCHAR(255),
    city VARCHAR(100),
    country VARCHAR(100),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    last_login_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS shopping_carts (
    id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL UNIQUE,
    status ENUM('active', 'checked_out', 'abandoned') NOT NULL DEFAULT 'active',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_cart_customer
        FOREIGN KEY (customer_id) REFERENCES customers(id)
        ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS cart_items (
    id INT AUTO_INCREMENT PRIMARY KEY,
    cart_id INT NOT NULL,
    shoe_id INT NOT NULL,
    selected_size VARCHAR(20),
    quantity INT NOT NULL DEFAULT 1,
    unit_price_usd DECIMAL(10, 2) NOT NULL,
    added_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_cart_item_cart
        FOREIGN KEY (cart_id) REFERENCES shopping_carts(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_cart_item_shoe
        FOREIGN KEY (shoe_id) REFERENCES shoes(id)
        ON DELETE RESTRICT,
    CONSTRAINT uq_cart_shoe_size
        UNIQUE (cart_id, shoe_id, selected_size),
    CONSTRAINT chk_cart_qty CHECK (quantity > 0)
);

CREATE TABLE IF NOT EXISTS orders (
    id INT AUTO_INCREMENT PRIMARY KEY,
    order_number VARCHAR(40) NOT NULL UNIQUE,
    customer_id INT NOT NULL,
    cart_id INT NULL,
    fulfillment_method ENUM('delivery', 'pickup') NOT NULL DEFAULT 'delivery',
    fulfillment_schedule VARCHAR(160),
    payment_method VARCHAR(60),
    delivery_status ENUM('pending', 'processing', 'out_for_delivery', 'ready_for_pickup', 'delivered', 'cancelled')
        NOT NULL DEFAULT 'pending',
    payment_status ENUM('unpaid', 'paid', 'refunded') NOT NULL DEFAULT 'paid',
    total_items INT NOT NULL DEFAULT 0,
    total_amount_usd DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    delivery_location VARCHAR(150),
    delivery_city VARCHAR(100),
    delivery_notes VARCHAR(255),
    ordered_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    delivered_at TIMESTAMP NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_order_customer
        FOREIGN KEY (customer_id) REFERENCES customers(id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_order_cart
        FOREIGN KEY (cart_id) REFERENCES shopping_carts(id)
        ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS order_items (
    id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    shoe_id INT NOT NULL,
    selected_size VARCHAR(20),
    quantity INT NOT NULL,
    unit_price_usd DECIMAL(10, 2) NOT NULL,
    line_total_usd DECIMAL(10, 2) GENERATED ALWAYS AS (quantity * unit_price_usd) STORED,
    CONSTRAINT fk_order_item_order
        FOREIGN KEY (order_id) REFERENCES orders(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_order_item_shoe
        FOREIGN KEY (shoe_id) REFERENCES shoes(id)
        ON DELETE RESTRICT
);

-- Seed 48 shoe models idempotently using INSERT IGNORE
INSERT IGNORE INTO shoes (
    sku, model_name, brand, category, colorway, primary_color,
    size_range, available_sizes, material, price_usd, stock_quantity,
    featured, image_url, description
) VALUES
('SL-001', 'AeroPulse Cobalt X', 'SneakyLab', 'Running', 'Cobalt / Obsidian', 'Blue', 'US 7-12', '7,8,9,10,11,12', 'Engineered Mesh', 165.00, 12, TRUE, 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=800&q=80', 'Featherweight carbon-plated road runner tuned for daily tempo sessions.'),
('SL-002', 'StrideMax Volt Pro', 'SneakyLab', 'Running', 'Volt / Slate', 'Green', 'US 7-12', '7,8,9,10,11,12', 'Knit Mesh', 150.00, 16, TRUE, 'https://images.unsplash.com/photo-1606107557195-0e29a4b5b4aa?auto=format&fit=crop&w=800&q=80', 'High-rebound cushioning built for long-distance pavement mileage.'),
('SL-003', 'CourtKing Retro Low', 'ApexKicks', 'Basketball', 'Summit White / Crimson', 'White', 'US 8-13', '8,9,10,11,12,13', 'Full-Grain Leather', 140.00, 14, TRUE, 'https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=800&q=80', 'Low-top court classic with herringbone traction and ankle lockdown.'),
('SL-004', 'TerraGrip Ridge GTX', 'TrailForge', 'Trail Running', 'Moss / Charcoal', 'Green', 'US 7-12', '7,8,9,11,12', 'Ripstop Mesh', 175.00, 9, FALSE, 'https://images.unsplash.com/photo-1551107696-a4b0c5a0d9a2?auto=format&fit=crop&w=800&q=80', 'Aggressive lugs and weather-resistant upper for muddy mountain trails.'),
('SL-005', 'MetroGlide Slip-On', 'UrbanStep', 'Lifestyle', 'Triple Black', 'Black', 'US 6-12', '6,7,8,9,10,11,12', 'Primeknit', 110.00, 22, FALSE, 'https://images.unsplash.com/photo-1525966222134-fcfa99b8ae77?auto=format&fit=crop&w=800&q=80', 'Everyday slip-on commuter sneaker with soft EVA midsole.'),
('SL-006', 'HoopsAscent Mid 2', 'ApexKicks', 'Basketball', 'University Gold / Onyx', 'Yellow', 'US 8-13', '8,9,10,11,12', 'Synthetic Leather', 155.00, 11, FALSE, 'https://images.unsplash.com/photo-1600185365926-3a2ce3cdb9eb?auto=format&fit=crop&w=800&q=80', 'Responsive forefoot cushioning for quick cuts and vertical lift.'),
('SL-007', 'FlexLift Metcon 9', 'IronSole', 'Training', 'Iron Grey / Crimson', 'Grey', 'US 7-13', '7,8,9,10,11,12,13', 'Ballistic Mesh', 135.00, 15, FALSE, 'https://images.unsplash.com/photo-1539185441755-769473a23570?auto=format&fit=crop&w=800&q=80', 'Wide flat heel for heavy lifts paired with flexible forefoot for sprints.'),
('SL-008', 'CloudDrift Recovery', 'AeroFlow', 'Recovery', 'Ice Blue / Cloud', 'Blue', 'US 6-12', '6,7,8,9,10,11,12', 'Dual-Density Foam', 95.00, 24, FALSE, 'https://images.unsplash.com/photo-1560769629-975ec94e6a86?auto=format&fit=crop&w=800&q=80', 'Plush post-run recovery shoe designed to relieve tired feet.'),
('SL-009', 'SkatePro Vulc Gum', 'GrindHouse', 'Skateboarding', 'Jet Black / Gum', 'Black', 'US 7-12', '7,8,9,10,11', 'Suede & Nubuck', 105.00, 13, FALSE, 'https://images.unsplash.com/photo-1515955656352-a1fa3ffcd111?auto=format&fit=crop&w=800&q=80', 'Abrasion-resistant suede upper with sticky vulcanized gum outsole.'),
('SL-010', 'VelocityTrack Spike', 'SneakyLab', 'Running', 'Solar Flare / White', 'Orange', 'US 7-12', '7,8,9,10,11,12', 'Woven Mesh', 180.00, 7, TRUE, 'https://images.unsplash.com/photo-1584735175315-9d5df23860e6?auto=format&fit=crop&w=800&q=80', 'Snug racing last with responsive sprint plate for track intervals.'),
('SL-011', 'BreezeWalk Knit', 'UrbanStep', 'Lifestyle', 'Sandstone / Cream', 'Beige', 'US 6-11', '6,7,8,9,10,11', 'Breathable Mesh', 115.00, 18, FALSE, 'https://images.unsplash.com/photo-1595950653106-6c9ebd614d3a?auto=format&fit=crop&w=800&q=80', 'All-day walking silhouette with contoured arch support.'),
('SL-012', 'SummitHike Mid WP', 'TrailForge', 'Trail Running', 'Espresso / Rust', 'Brown', 'US 8-13', '8,9,10,11,12,13', 'Full-Grain Leather', 190.00, 10, FALSE, 'https://images.unsplash.com/photo-1520256862855-398228c41684?auto=format&fit=crop&w=800&q=80', 'Supportive mid-cut hiking shoe built for rocky backroads.'),
('SL-013', 'AeroPulse Crimson X', 'SneakyLab', 'Running', 'Crimson / Carbon', 'Red', 'US 7-12', '7,8,9,10,11,12', 'Engineered Mesh', 165.00, 8, TRUE, 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=800&q=80', 'High-visibility race colorway of the AeroPulse carbon trainer.'),
('SL-014', 'HeritageCourt 88', 'ApexKicks', 'Lifestyle', 'Sail / Navy', 'White', 'US 7-12', '7,8,9,10,11,12', 'Full-Grain Leather', 125.00, 17, FALSE, 'https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=800&q=80', 'Clean retro court profile that pairs easily with denim or chinos.'),
('SL-015', 'TurfBlitz Speed', 'IronSole', 'Training', 'Steel / Electric Blue', 'Grey', 'US 8-13', '8,9,10,12,13', 'Knit Mesh', 130.00, 12, FALSE, 'https://images.unsplash.com/photo-1539185441755-769473a23570?auto=format&fit=crop&w=800&q=80', 'Multi-surface agility trainer built for ladder drills and sled pushes.'),
('SL-016', 'DuneRunner Ultra', 'TrailForge', 'Trail Running', 'Canyon Clay / Ochre', 'Orange', 'US 7-12', '7,8,9,10,11,12', 'Ripstop Mesh', 170.00, 9, FALSE, 'https://images.unsplash.com/photo-1551107696-a4b0c5a0d9a2?auto=format&fit=crop&w=800&q=80', 'Extra stack height and debris collar for ultra-distance trail runs.'),
('SL-017', 'SolsticeSlip Mule', 'AeroFlow', 'Recovery', 'Olive / Stone', 'Green', 'US 6-12', '6,8,9,10,11,12', 'Dual-Density Foam', 85.00, 26, FALSE, 'https://images.unsplash.com/photo-1560769629-975ec94e6a86?auto=format&fit=crop&w=800&q=80', 'Easy-on contoured slide for lounging and post-workout recovery.'),
('SL-018', 'KickflipLow Canvas', 'GrindHouse', 'Skateboarding', 'Navy / Bone', 'Blue', 'US 7-12', '7,8,9,10,11,12', 'Primeknit', 90.00, 19, FALSE, 'https://images.unsplash.com/photo-1515955656352-a1fa3ffcd111?auto=format&fit=crop&w=800&q=80', 'Classic low-top skate shoe with reinforced ollie zone.'),
('SL-019', 'NimbusPace 4', 'AeroFlow', 'Running', 'Pearl / Silver', 'White', 'US 6-12', '6,7,8,9,10,11,12', 'Engineered Mesh', 155.00, 15, FALSE, 'https://images.unsplash.com/photo-1606107557195-0e29a4b5b4aa?auto=format&fit=crop&w=800&q=80', 'Neutral daily trainer focused on smooth heel-to-toe transitions.'),
('SL-020', 'ApexCourt Elite Low', 'ApexKicks', 'Basketball', 'Shadow / Violet', 'Purple', 'US 8-13', '8,9,10,11,12,13', 'Synthetic Leather', 160.00, 10, TRUE, 'https://images.unsplash.com/photo-1600185365926-3a2ce3cdb9eb?auto=format&fit=crop&w=800&q=80', 'Lightweight guard shoe engineered for rapid lateral containment.'),
('SL-021', 'CyberCourt 88', 'ApexKicks', 'Basketball', 'Electric Blue / White', 'Blue', 'US 7-13', '7,8,9,10,11,12,13', 'Full-Grain Leather', 175.00, 11, TRUE, 'https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=800&q=80', 'High-contrast court silhouette with crisp leather overlays.'),
('SL-022', 'Monolith Suede 990', 'NorthCraft', 'Lifestyle', 'Storm Grey / Navy', 'Grey', 'US 7-12', '7,8,9,10,11,12', 'Suede & Nubuck', 215.00, 8, TRUE, 'https://images.unsplash.com/photo-1595950653106-6c9ebd614d3a?auto=format&fit=crop&w=800&q=80', 'Heritage runner crafted from plush pigskin suede and mesh.'),
('SL-023', 'Obsidian Drift Pro', 'SneakyLab', 'Running', 'Triple Obsidian', 'Black', 'US 7-13', '7,8,9,10,11,12,13', 'Suede & Nubuck', 158.00, 14, TRUE, 'https://images.unsplash.com/photo-1525966222134-fcfa99b8ae77?auto=format&fit=crop&w=800&q=80', 'Stealth-toned daily trainer with responsive energy return.'),
('SL-024', 'Onyx Patent Court', 'LuxStride', 'Lifestyle', 'Gloss Black / Sapphire', 'Black', 'US 7-12', '7,8,9,10,11,12', 'Synthetic Leather', 285.00, 6, TRUE, 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=800&q=80', 'Statement low-top finished with glossy patent accents and sapphire piping.'),
('SL-025', 'HydroRun Vapor', 'SneakyLab', 'Running', 'Glacier / Cobalt', 'Blue', 'US 7-12', '7,8,9,10,11,12', 'Engineered Mesh', 152.00, 13, FALSE, 'https://images.unsplash.com/photo-1606107557195-0e29a4b5b4aa?auto=format&fit=crop&w=800&q=80', 'Breathable open-weave upper built for warm weather runs.'),
('SL-026', 'GraniteRidge Trail', 'TrailForge', 'Trail Running', 'Granite / Signal Blue', 'Grey', 'US 8-13', '8,9,10,11,12,13', 'Ripstop Mesh', 168.00, 10, FALSE, 'https://images.unsplash.com/photo-1551107696-a4b0c5a0d9a2?auto=format&fit=crop&w=800&q=80', 'Rock-plate protection with sticky trail rubber for technical climbs.'),
('SL-027', 'TitanLift Pro', 'IronSole', 'Training', 'Carbon / Cobalt', 'Black', 'US 7-13', '7,8,9,10,11,12,13', 'Full-Grain Leather', 148.00, 12, FALSE, 'https://images.unsplash.com/photo-1539185441755-769473a23570?auto=format&fit=crop&w=800&q=80', 'Reinforced heel stability for barbell strength and conditioning.'),
('SL-028', 'NordicGlide 3', 'NorthCraft', 'Running', 'Fjord Blue / Mist', 'Blue', 'US 7-12', '7,8,9,10,11,12', 'Knit Mesh', 162.00, 15, FALSE, 'https://images.unsplash.com/photo-1584735175315-9d5df23860e6?auto=format&fit=crop&w=800&q=80', 'Balanced daily cushion with a structured heel counter.'),
('SL-029', 'VelvetCourt Low', 'LuxStride', 'Lifestyle', 'Midnight / Ice', 'Blue', 'US 6-12', '6,7,8,9,10,11,12', 'Suede & Nubuck', 220.00, 7, FALSE, 'https://images.unsplash.com/photo-1515955656352-a1fa3ffcd111?auto=format&fit=crop&w=800&q=80', 'Soft midnight suede low-top with contrast ice-blue outsole.'),
('SL-030', 'PulseFlex Trainer', 'AeroFlow', 'Training', 'Cobalt / White', 'Blue', 'US 7-12', '7,8,9,10,11,12', 'Engineered Mesh', 120.00, 20, FALSE, 'https://images.unsplash.com/photo-1595950653106-6c9ebd614d3a?auto=format&fit=crop&w=800&q=80', 'Versatile gym shoe for HIIT circuits, rowing, and turf work.'),
('SL-031', 'Brimstone Dunk Low', 'GrindHouse', 'Skateboarding', 'Ember / Charcoal', 'Red', 'US 7-12', '7,8,9,10,11', 'Suede & Nubuck', 112.00, 14, FALSE, 'https://images.unsplash.com/photo-1520256862855-398228c41684?auto=format&fit=crop&w=800&q=80', 'Padded collar and zoom-style heel cushion for board feel.'),
('SL-032', 'HorizonWalk Runner', 'UrbanStep', 'Lifestyle', 'Slate / Royal Blue', 'Grey', 'US 6-12', '6,7,8,9,10,11,12', 'Primeknit', 118.00, 16, FALSE, 'https://images.unsplash.com/photo-1525966222134-fcfa99b8ae77?auto=format&fit=crop&w=800&q=80', 'Lightweight stretch-knit upper for effortless travel days.'),
('SL-033', 'VortexHoops Mid', 'ApexKicks', 'Basketball', 'Obsidian / Cobalt', 'Black', 'US 8-13', '8,9,10,11,12,13', 'Synthetic Leather', 168.00, 9, FALSE, 'https://images.unsplash.com/photo-1600185365926-3a2ce3cdb9eb?auto=format&fit=crop&w=800&q=80', 'Mid-cut support with dual-density court cushioning.'),
('SL-034', 'ZenithSlide Plus', 'AeroFlow', 'Recovery', 'Abyssal Blue', 'Blue', 'US 6-12', '6,7,8,9,10,11,12', 'Dual-Density Foam', 78.00, 28, FALSE, 'https://images.unsplash.com/photo-1560769629-975ec94e6a86?auto=format&fit=crop&w=800&q=80', 'Deep heel cup and soft footbed for post-match recovery.'),
('SL-035', 'CanyonTrek Low', 'TrailForge', 'Trail Running', 'Sand / Forest', 'Beige', 'US 7-12', '7,8,9,10,11,12', 'Ripstop Mesh', 154.00, 11, FALSE, 'https://images.unsplash.com/photo-1551107696-a4b0c5a0d9a2?auto=format&fit=crop&w=800&q=80', 'Nimble trail shoe built for fast packed dirt and gravel.'),
('SL-036', 'ForgeCross 2', 'IronSole', 'Training', 'Onyx / Volt', 'Black', 'US 7-13', '7,8,9,10,11,12,13', 'Knit Mesh', 138.00, 13, FALSE, 'https://images.unsplash.com/photo-1539185441755-769473a23570?auto=format&fit=crop&w=800&q=80', 'Durable cage wrap for rope climbs and lateral shuffles.'),
('SL-037', 'FjordWalk Suede', 'NorthCraft', 'Lifestyle', 'Deep Navy / Chalk', 'Blue', 'US 7-12', '7,8,9,10,11,12', 'Suede & Nubuck', 185.00, 8, FALSE, 'https://images.unsplash.com/photo-1595950653106-6c9ebd614d3a?auto=format&fit=crop&w=800&q=80', 'Refined navy suede sneaker with crisp chalk midsole.'),
('SL-038', 'MirageCarbon Elite', 'SneakyLab', 'Running', 'Electric Cyan / Black', 'Blue', 'US 7-12', '7,8,9,10,11,12', 'Engineered Mesh', 210.00, 6, TRUE, 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=800&q=80', 'Race-day carbon fiber plate built for personal-best 10K and half-marathons.'),
('SL-039', 'RiftSkate Mid', 'GrindHouse', 'Skateboarding', 'Carbon / Cobalt', 'Black', 'US 7-12', '7,8,9,10,11,12', 'Full-Grain Leather', 116.00, 12, FALSE, 'https://images.unsplash.com/photo-1515955656352-a1fa3ffcd111?auto=format&fit=crop&w=800&q=80', 'Ankle-friendly mid-top skate shoe with impact insole.'),
('SL-040', 'MetroLuxe Runner', 'LuxStride', 'Lifestyle', 'Espresso / Gold', 'Brown', 'US 7-12', '7,8,9,10,11,12', 'Full-Grain Leather', 240.00, 7, FALSE, 'https://images.unsplash.com/photo-1520256862855-398228c41684?auto=format&fit=crop&w=800&q=80', 'Elevated leather runner with brushed metallic trim.'),
('SL-041', 'SkylineKnit 2', 'UrbanStep', 'Lifestyle', 'Cobalt / White', 'Blue', 'US 6-12', '6,7,8,9,10,11,12', 'Primeknit', 122.00, 17, FALSE, 'https://images.unsplash.com/photo-1525966222134-fcfa99b8ae77?auto=format&fit=crop&w=800&q=80', 'Sock-like knit collar with flexible street outsole.'),
('SL-042', 'PivotCourt High', 'ApexKicks', 'Basketball', 'Crimson / Black', 'Red', 'US 8-13', '8,9,10,11,12,13', 'Full-Grain Leather', 172.00, 9, FALSE, 'https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=800&q=80', 'Classic high-top basketball build with locked-in midfoot strap.'),
('SL-043', 'BreezeFoam Slide', 'AeroFlow', 'Recovery', 'Obsidian / Royal', 'Black', 'US 6-12', '6,7,8,9,10,11,12', 'Dual-Density Foam', 82.00, 25, FALSE, 'https://images.unsplash.com/photo-1560769629-975ec94e6a86?auto=format&fit=crop&w=800&q=80', 'Ultra-light recovery slide with textured grip footbed.'),
('SL-044', 'AlpinePeak GTX', 'TrailForge', 'Trail Running', 'Slate / Cobalt', 'Grey', 'US 7-13', '7,8,9,10,11,12,13', 'Ripstop Mesh', 188.00, 8, FALSE, 'https://images.unsplash.com/photo-1551107696-a4b0c5a0d9a2?auto=format&fit=crop&w=800&q=80', 'Rugged all-terrain runner with high-traction lugged outsole.'),
('SL-045', 'CoreStrength Trainer', 'IronSole', 'Training', 'Navy / Grey', 'Blue', 'US 7-12', '7,8,9,10,11,12', 'Engineered Mesh', 128.00, 14, FALSE, 'https://images.unsplash.com/photo-1539185441755-769473a23570?auto=format&fit=crop&w=800&q=80', 'Balanced everyday workout shoe with stable heel base.'),
('SL-046', 'SolsticeKnit Pro', 'NorthCraft', 'Running', 'Oat / Cobalt', 'Beige', 'US 6-12', '6,7,8,9,10,11,12', 'Knit Mesh', 159.00, 11, FALSE, 'https://images.unsplash.com/photo-1606107557195-0e29a4b5b4aa?auto=format&fit=crop&w=800&q=80', 'Soft neutral runner with breathable knit zones.'),
('SL-047', 'GrindLine Suede', 'GrindHouse', 'Skateboarding', 'Charcoal / White', 'Grey', 'US 7-12', '7,8,9,10,11,12', 'Suede & Nubuck', 108.00, 15, FALSE, 'https://images.unsplash.com/photo-1515955656352-a1fa3ffcd111?auto=format&fit=crop&w=800&q=80', 'Clean skate silhouette with durable double-stitched toe cap.'),
('SL-048', 'SovereignCourt Low', 'LuxStride', 'Lifestyle', 'Sapphire / Cream', 'Blue', 'US 7-12', '7,8,9,10,11,12', 'Full-Grain Leather', 260.00, 5, TRUE, 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=800&q=80', 'Limited-run sapphire leather court shoe with stitched cupsole.');
