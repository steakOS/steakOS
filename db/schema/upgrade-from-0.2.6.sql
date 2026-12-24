-- Upgrade a 0.2.6 production database to the 0.3.8 schema.
-- Idempotent. Safe after the 0.3.8 pack and safe to repeat.
CREATE SEQUENCE IF NOT EXISTS public.hibernate_sequence START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
CREATE TABLE IF NOT EXISTS public.analytics_project (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    hypothesis text,
    model_note text,
    report_note text,
    project_status character varying(32) NOT NULL,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'analytics_project_pkey') THEN
        ALTER TABLE public.analytics_project ADD CONSTRAINT analytics_project_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.architecture_decision (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    principle_id bigint,
    choice text,
    roadmap_note text,
    decision_status character varying(32) NOT NULL,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'architecture_decision_pkey') THEN
        ALTER TABLE public.architecture_decision ADD CONSTRAINT architecture_decision_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.architecture_principle (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    statement text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'architecture_principle_pkey') THEN
        ALTER TABLE public.architecture_principle ADD CONSTRAINT architecture_principle_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.business_model (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    variant_note text,
    governance_note text,
    model_status character varying(32) NOT NULL,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'business_model_pkey') THEN
        ALTER TABLE public.business_model ADD CONSTRAINT business_model_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.change_board (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    meet_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'change_board_pkey') THEN
        ALTER TABLE public.change_board ADD CONSTRAINT change_board_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.change_board_decision (
    id bigint NOT NULL,
    version bigint NOT NULL,
    board_id bigint NOT NULL,
    change_id bigint,
    outcome character varying(32) NOT NULL,
    note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'change_board_decision_pkey') THEN
        ALTER TABLE public.change_board_decision ADD CONSTRAINT change_board_decision_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.change_program (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    phase character varying(32) NOT NULL,
    current_note text,
    future_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'change_program_pkey') THEN
        ALTER TABLE public.change_program ADD CONSTRAINT change_program_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.contact_queue (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    channel character varying(64),
    waiting_count integer,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'contact_queue_pkey') THEN
        ALTER TABLE public.contact_queue ADD CONSTRAINT contact_queue_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.cpq_configuration (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    description character varying(4000),
    customer_id bigint,
    choices text,
    price_note character varying(255),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'cpq_configuration_pkey') THEN
        ALTER TABLE public.cpq_configuration ADD CONSTRAINT cpq_configuration_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.delivery_run (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    reference character varying(128),
    run_state character varying(7) NOT NULL,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'delivery_run_pkey') THEN
        ALTER TABLE public.delivery_run ADD CONSTRAINT delivery_run_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.demand_plan (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    period character varying(32),
    demand_note character varying(4000),
    materials_note character varying(4000),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'demand_plan_pkey') THEN
        ALTER TABLE public.demand_plan ADD CONSTRAINT demand_plan_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.depreciation_run (
    id bigint NOT NULL,
    version bigint NOT NULL,
    fixed_asset_id bigint NOT NULL,
    period character varying(16) NOT NULL,
    amount numeric(19,2) NOT NULL,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'depreciation_run_pkey') THEN
        ALTER TABLE public.depreciation_run ADD CONSTRAINT depreciation_run_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.design_authority (
    id bigint NOT NULL,
    version bigint NOT NULL,
    stage_name character varying(32) NOT NULL,
    holder character varying(255) NOT NULL,
    handoff_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'design_authority_pkey') THEN
        ALTER TABLE public.design_authority ADD CONSTRAINT design_authority_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.distribution_plan (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    period character varying(32),
    note character varying(4000),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'distribution_plan_pkey') THEN
        ALTER TABLE public.distribution_plan ADD CONSTRAINT distribution_plan_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.ehs_capability (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    program_id bigint NOT NULL,
    note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ehs_capability_pkey') THEN
        ALTER TABLE public.ehs_capability ADD CONSTRAINT ehs_capability_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.ehs_program (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    standard_id bigint,
    program_status character varying(32) NOT NULL,
    aim_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ehs_program_pkey') THEN
        ALTER TABLE public.ehs_program ADD CONSTRAINT ehs_program_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.ehs_standard (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    citation character varying(255),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ehs_standard_pkey') THEN
        ALTER TABLE public.ehs_standard ADD CONSTRAINT ehs_standard_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.employee_benefit (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    pay_form character varying(7) NOT NULL,
    note character varying(4000),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'employee_benefit_pkey') THEN
        ALTER TABLE public.employee_benefit ADD CONSTRAINT employee_benefit_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.experience_strategy (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    promise_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'experience_strategy_pkey') THEN
        ALTER TABLE public.experience_strategy ADD CONSTRAINT experience_strategy_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.field_job (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    site character varying(255),
    when_note character varying(128),
    job_state character varying(9) NOT NULL,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'field_job_pkey') THEN
        ALTER TABLE public.field_job ADD CONSTRAINT field_job_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.fixed_asset (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    description character varying(4000),
    cost numeric(19,2),
    useful_life_months integer,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fixed_asset_pkey') THEN
        ALTER TABLE public.fixed_asset ADD CONSTRAINT fixed_asset_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.installed_configuration (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    site character varying(255),
    note character varying(4000),
    bom_id bigint,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'installed_configuration_pkey') THEN
        ALTER TABLE public.installed_configuration ADD CONSTRAINT installed_configuration_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.internal_assessment (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    assessment_kind character varying(32) NOT NULL,
    finding text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'internal_assessment_pkey') THEN
        ALTER TABLE public.internal_assessment ADD CONSTRAINT internal_assessment_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.ip_record (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    record_kind character varying(32) NOT NULL,
    citation character varying(255),
    review_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ip_record_pkey') THEN
        ALTER TABLE public.ip_record ADD CONSTRAINT ip_record_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.knowledge_capability (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    strategy_note text,
    gap_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'knowledge_capability_pkey') THEN
        ALTER TABLE public.knowledge_capability ADD CONSTRAINT knowledge_capability_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.kpi_definition (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    process_note character varying(255),
    target character varying(128),
    unit character varying(64),
    benchmark_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'kpi_definition_pkey') THEN
        ALTER TABLE public.kpi_definition ADD CONSTRAINT kpi_definition_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.kpi_reading (
    id bigint NOT NULL,
    version bigint NOT NULL,
    kpi_id bigint,
    standard_ref_id bigint,
    period character varying(64),
    reading_value character varying(128),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'kpi_reading_pkey') THEN
        ALTER TABLE public.kpi_reading ADD CONSTRAINT kpi_reading_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.last_mile_shipment (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    destination character varying(255),
    note character varying(4000),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'last_mile_shipment_pkey') THEN
        ALTER TABLE public.last_mile_shipment ADD CONSTRAINT last_mile_shipment_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.master_schedule (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    period character varying(32),
    item_note character varying(4000),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'master_schedule_pkey') THEN
        ALTER TABLE public.master_schedule ADD CONSTRAINT master_schedule_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.mes_report (
    id bigint NOT NULL,
    version bigint NOT NULL,
    route_step_id bigint NOT NULL,
    report_state character varying(7) NOT NULL,
    note character varying(4000),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'mes_report_pkey') THEN
        ALTER TABLE public.mes_report ADD CONSTRAINT mes_report_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.process_improvement (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    process_name character varying(255),
    action_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'process_improvement_pkey') THEN
        ALTER TABLE public.process_improvement ADD CONSTRAINT process_improvement_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.process_measure (
    id bigint NOT NULL,
    version bigint NOT NULL,
    process_name character varying(255) NOT NULL,
    measure_name character varying(255) NOT NULL,
    measure_value character varying(128),
    period character varying(64),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'process_measure_pkey') THEN
        ALTER TABLE public.process_measure ADD CONSTRAINT process_measure_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.product_recall (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    product_note character varying(255),
    hazard_note character varying(4000),
    recall_state character varying(13) NOT NULL,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'product_recall_pkey') THEN
        ALTER TABLE public.product_recall ADD CONSTRAINT product_recall_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.production_route (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    product_note character varying(255),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'production_route_pkey') THEN
        ALTER TABLE public.production_route ADD CONSTRAINT production_route_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.quality_control (
    id bigint NOT NULL,
    version bigint NOT NULL,
    system_id bigint NOT NULL,
    method character varying(255) NOT NULL,
    sample_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'quality_control_pkey') THEN
        ALTER TABLE public.quality_control ADD CONSTRAINT quality_control_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.quality_system (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    requirement_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'quality_system_pkey') THEN
        ALTER TABLE public.quality_system ADD CONSTRAINT quality_system_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.recall_policy (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    strategy_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'recall_policy_pkey') THEN
        ALTER TABLE public.recall_policy ADD CONSTRAINT recall_policy_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.resource_dispatch (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    resources character varying(1000) NOT NULL,
    note character varying(4000),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'resource_dispatch_pkey') THEN
        ALTER TABLE public.resource_dispatch ADD CONSTRAINT resource_dispatch_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.restructure_project (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    deal_kind character varying(32) NOT NULL,
    impact_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'restructure_project_pkey') THEN
        ALTER TABLE public.restructure_project ADD CONSTRAINT restructure_project_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.route_step (
    id bigint NOT NULL,
    version bigint NOT NULL,
    route_id bigint NOT NULL,
    sequence_no integer NOT NULL,
    work_center character varying(128),
    instruction character varying(4000),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'route_step_pkey') THEN
        ALTER TABLE public.route_step ADD CONSTRAINT route_step_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.sales_channel (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    description character varying(4000),
    mode character varying(32) NOT NULL,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'sales_channel_pkey') THEN
        ALTER TABLE public.sales_channel ADD CONSTRAINT sales_channel_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.sales_partner (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    description character varying(4000),
    role character varying(128),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'sales_partner_pkey') THEN
        ALTER TABLE public.sales_partner ADD CONSTRAINT sales_partner_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.sla_credit (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    tier character varying(64),
    credit_amount character varying(64),
    note character varying(4000),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'sla_credit_pkey') THEN
        ALTER TABLE public.sla_credit ADD CONSTRAINT sla_credit_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.stage_gate (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    gate character varying(32) NOT NULL,
    site_note character varying(255),
    gate_status character varying(32) NOT NULL,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'stage_gate_pkey') THEN
        ALTER TABLE public.stage_gate ADD CONSTRAINT stage_gate_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.storefront (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    description character varying(4000),
    url character varying(512),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'storefront_pkey') THEN
        ALTER TABLE public.storefront ADD CONSTRAINT storefront_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.strategic_factor (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    factor_type character varying(32) NOT NULL,
    score character varying(64),
    unit_name character varying(255),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'strategic_factor_pkey') THEN
        ALTER TABLE public.strategic_factor ADD CONSTRAINT strategic_factor_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.strategic_initiative (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    phase character varying(32) NOT NULL,
    note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'strategic_initiative_pkey') THEN
        ALTER TABLE public.strategic_initiative ADD CONSTRAINT strategic_initiative_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.strategy_message (
    id bigint NOT NULL,
    version bigint NOT NULL,
    audience character varying(32) NOT NULL,
    message_note text NOT NULL,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'strategy_message_pkey') THEN
        ALTER TABLE public.strategy_message ADD CONSTRAINT strategy_message_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.tax_filing (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    period character varying(16) NOT NULL,
    filing_state character varying(5) NOT NULL,
    note character varying(4000),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'tax_filing_pkey') THEN
        ALTER TABLE public.tax_filing ADD CONSTRAINT tax_filing_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.taxonomy_term (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    parent_id bigint,
    system_of_record character varying(255),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'taxonomy_term_pkey') THEN
        ALTER TABLE public.taxonomy_term ADD CONSTRAINT taxonomy_term_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.test_market (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    plan_note text,
    result_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'test_market_pkey') THEN
        ALTER TABLE public.test_market ADD CONSTRAINT test_market_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.training_course (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    description character varying(4000),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'training_course_pkey') THEN
        ALTER TABLE public.training_course ADD CONSTRAINT training_course_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.training_record (
    id bigint NOT NULL,
    version bigint NOT NULL,
    course_id bigint NOT NULL,
    person_name character varying(255) NOT NULL,
    completed character varying(3) NOT NULL,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'training_record_pkey') THEN
        ALTER TABLE public.training_record ADD CONSTRAINT training_record_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.treasury_hedge (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    instrument character varying(128),
    notional character varying(64),
    note character varying(4000),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'treasury_hedge_pkey') THEN
        ALTER TABLE public.treasury_hedge ADD CONSTRAINT treasury_hedge_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.unit_strategy (
    id bigint NOT NULL,
    version bigint NOT NULL,
    unit_name character varying(255) NOT NULL,
    strategy_note text,
    competency_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'unit_strategy_pkey') THEN
        ALTER TABLE public.unit_strategy ADD CONSTRAINT unit_strategy_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.warehouse_site (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    site character varying(255),
    coordinates_with character varying(255),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'warehouse_site_pkey') THEN
        ALTER TABLE public.warehouse_site ADD CONSTRAINT warehouse_site_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.warranty_policy (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    terms_note text,
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'warranty_policy_pkey') THEN
        ALTER TABLE public.warranty_policy ADD CONSTRAINT warranty_policy_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.webhook_delivery (
    id bigint NOT NULL,
    version bigint NOT NULL,
    delivery_id character varying(200) NOT NULL
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'webhook_delivery_pkey') THEN
        ALTER TABLE public.webhook_delivery ADD CONSTRAINT webhook_delivery_pkey PRIMARY KEY (id);
    END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.workforce_measure (
    id bigint NOT NULL,
    version bigint NOT NULL,
    name character varying(255) NOT NULL,
    period character varying(32),
    measure_value character varying(64),
    access character varying(4000),
    classification character varying(128),
    deputy_npub character varying(200),
    npub_owner character varying(200) NOT NULL,
    protection character varying(32),
    status character varying(64),
    tags character varying(2000),
    type character varying(64)
);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'workforce_measure_pkey') THEN
        ALTER TABLE public.workforce_measure ADD CONSTRAINT workforce_measure_pkey PRIMARY KEY (id);
    END IF;
END $$;
-- A Standards-desk reading names a Standard. The old kpi_id parent may be empty.
ALTER TABLE public.kpi_reading ADD COLUMN IF NOT EXISTS standard_ref_id bigint;
ALTER TABLE public.kpi_reading ALTER COLUMN kpi_id DROP NOT NULL;
ALTER TABLE public.address ADD COLUMN IF NOT EXISTS owner_kind character varying(16);
ALTER TABLE public.address ADD COLUMN IF NOT EXISTS owner_id bigint;
ALTER TABLE public.address ADD COLUMN IF NOT EXISTS role_billing boolean;
ALTER TABLE public.address ADD COLUMN IF NOT EXISTS role_delivery boolean;
ALTER TABLE public.address ADD COLUMN IF NOT EXISTS role_registered boolean;
ALTER TABLE public.bill_of_materials ADD COLUMN IF NOT EXISTS bom_stage character varying(16);
ALTER TABLE public.bill_of_materials ADD COLUMN IF NOT EXISTS structure_level integer;
ALTER TABLE public.bill_of_materials ADD COLUMN IF NOT EXISTS parent_bom_id bigint;
ALTER TABLE public.change_request ADD COLUMN IF NOT EXISTS phase character varying(32);
ALTER TABLE public.change_request ADD COLUMN IF NOT EXISTS current_note text;
ALTER TABLE public.change_request ADD COLUMN IF NOT EXISTS future_note text;
ALTER TABLE public.customer ADD COLUMN IF NOT EXISTS parent_customer_id bigint;
ALTER TABLE public.project_item ADD COLUMN IF NOT EXISTS assignee_agent_id bigint;
ALTER TABLE public.project_item ADD COLUMN IF NOT EXISTS assignee_human_npub character varying(128);
ALTER TABLE public.quality ADD COLUMN IF NOT EXISTS requirement_note text;
ALTER TABLE public.simple_type ADD COLUMN IF NOT EXISTS npub_owner character varying(200);
ALTER TABLE public.simple_type ADD COLUMN IF NOT EXISTS family character varying(64);
ALTER TABLE public.simple_type ADD COLUMN IF NOT EXISTS code character varying(32);
ALTER TABLE public.simple_type ADD COLUMN IF NOT EXISTS sort_order integer;
ALTER TABLE public.simple_type ADD COLUMN IF NOT EXISTS enabled boolean;
ALTER TABLE public.simple_type ADD COLUMN IF NOT EXISTS seeded boolean;
ALTER TABLE public.standard ADD COLUMN IF NOT EXISTS process_note character varying(255);
ALTER TABLE public.standard ADD COLUMN IF NOT EXISTS benchmark_note text;
ALTER TABLE public."user" ADD COLUMN IF NOT EXISTS last_totp_step bigint;
CREATE UNIQUE INDEX IF NOT EXISTS simple_type_npub_family_code_uk ON public.simple_type (npub_owner, family, code);
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO steakos;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO steakos;

ALTER TABLE public.task ADD COLUMN IF NOT EXISTS subject_kind character varying(40);
ALTER TABLE public.task ADD COLUMN IF NOT EXISTS subject_id bigint;
ALTER TABLE public.task ADD COLUMN IF NOT EXISTS draft_accept boolean;

CREATE TABLE IF NOT EXISTS public.desk_switch (
    id bigserial PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    npub_owner character varying(200) NOT NULL,
    desk character varying(40) NOT NULL,
    family character varying(80),
    code character varying(40),
    enabled boolean NOT NULL DEFAULT false
);
CREATE UNIQUE INDEX IF NOT EXISTS desk_switch_npub_desk_family_code_uk
    ON public.desk_switch (npub_owner, desk, family, code);

-- last_mile_shipment has no timestamp columns; promise_on_order stays date.
ALTER TABLE public.last_mile_shipment ADD COLUMN IF NOT EXISTS promise_on_order date;
ALTER TABLE public.last_mile_shipment ADD COLUMN IF NOT EXISTS arrival_at timestamp without time zone;

ALTER TABLE public.customer ADD COLUMN IF NOT EXISTS vendor_role boolean;
ALTER TABLE public.customer ADD COLUMN IF NOT EXISTS employee_role boolean;
ALTER TABLE public.customer ADD COLUMN IF NOT EXISTS stakeholder_role boolean;

ALTER TABLE public.customer_quote ADD COLUMN IF NOT EXISTS configuration_note text;
ALTER TABLE public.customer_quote ADD COLUMN IF NOT EXISTS bom_id bigint;
ALTER TABLE public.invoice ADD COLUMN IF NOT EXISTS order_id bigint;
ALTER TABLE public.invoice ADD COLUMN IF NOT EXISTS shipment_id bigint;
ALTER TABLE public.invoice ADD COLUMN IF NOT EXISTS tax_treatment_code character varying(32);

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = 'public' AND table_name = 'fixed_asset') THEN
        ALTER TABLE public.fixed_asset ADD COLUMN IF NOT EXISTS bom_line_id bigint;
        ALTER TABLE public.fixed_asset ADD COLUMN IF NOT EXISTS site_id bigint;
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = 'public' AND table_name = 'strategic_initiative') THEN
        ALTER TABLE public.strategic_initiative ADD COLUMN IF NOT EXISTS standard_id bigint;
        ALTER TABLE public.strategic_initiative ADD COLUMN IF NOT EXISTS project_id bigint;
        ALTER TABLE public.strategic_initiative ADD COLUMN IF NOT EXISTS channel_id bigint;
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = 'public' AND table_name = 'stage_gate') THEN
        ALTER TABLE public.stage_gate ADD COLUMN IF NOT EXISTS standard_id bigint;
        ALTER TABLE public.stage_gate ADD COLUMN IF NOT EXISTS quote_id bigint;
        ALTER TABLE public.stage_gate ADD COLUMN IF NOT EXISTS authority_stage character varying(32);
    END IF;
END $$;

GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO steakos;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO steakos;
