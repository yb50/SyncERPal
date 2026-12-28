-- Enforce non-null business identifiers

ALTER TABLE item ALTER COLUMN sku SET NOT NULL;

ALTER TABLE inventory_location ALTER COLUMN code SET NOT NULL;

ALTER TABLE app_user ALTER COLUMN username SET NOT NULL;

ALTER TABLE inventory_balance ALTER COLUMN item_id SET NOT NULL;

ALTER TABLE inventory_balance ALTER COLUMN location_id SET NOT NULL;


-- Enforce business-level uniqueness

ALTER TABLE item
ADD CONSTRAINT IF NOT EXISTS uk_item_sku
UNIQUE (sku);

ALTER TABLE inventory_location
ADD CONSTRAINT IF NOT EXISTS uk_inventory_location_code
UNIQUE (code);

ALTER TABLE app_user
ADD CONSTRAINT IF NOT EXISTS uk_app_user_username
UNIQUE (username);

ALTER TABLE inventory_balance
ADD CONSTRAINT IF NOT EXISTS uk_inventory_balance_item_location
UNIQUE (item_id, location_id);