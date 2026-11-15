-- 0.3.0 Gold BOM stages. Idempotent for databases GORM already altered.

ALTER TABLE bill_of_materials ADD COLUMN IF NOT EXISTS bom_stage varchar(16) NOT NULL DEFAULT 'PBOM';
ALTER TABLE bill_of_materials ADD COLUMN IF NOT EXISTS structure_level integer NOT NULL DEFAULT 1;
ALTER TABLE bill_of_materials ADD COLUMN IF NOT EXISTS parent_bom_id bigint;

ALTER TABLE bill_of_materials DROP CONSTRAINT IF EXISTS bill_of_materials_stage_chk;
ALTER TABLE bill_of_materials
    ADD CONSTRAINT bill_of_materials_stage_chk
    CHECK (bom_stage IN ('PBOM', 'IBOM', 'SBOM'));

ALTER TABLE bill_of_materials DROP CONSTRAINT IF EXISTS bill_of_materials_level_chk;
ALTER TABLE bill_of_materials
    ADD CONSTRAINT bill_of_materials_level_chk
    CHECK (structure_level >= 1 AND structure_level <= 12);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'bill_of_materials_parent_fk'
    ) THEN
        ALTER TABLE bill_of_materials
            ADD CONSTRAINT bill_of_materials_parent_fk
            FOREIGN KEY (parent_bom_id) REFERENCES bill_of_materials (id);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS bill_of_materials_parent_idx ON bill_of_materials (parent_bom_id);
CREATE INDEX IF NOT EXISTS bill_of_materials_stage_idx ON bill_of_materials (npub_owner, bom_stage);
