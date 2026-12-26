-- AWFS schema (all tables, indexes, constraints) — generated 2026-12-22 by pg_dump from awfs-db.
-- Load into an EMPTY database first, then data.sql:
--   psql -U admin -d awfs-db -f schema.sql
--   psql -U admin -d awfs-db -f data.sql
-- Includes flyway_schema_history, so the backend will NOT re-run V1..V5 on this database.

--
-- PostgreSQL database dump
--


-- Dumped from database version 17.12 (Debian 17.12-1.pgdg13+1)
-- Dumped by pg_dump version 17.12 (Debian 17.12-1.pgdg13+1)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: coupon; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.coupon (
    id uuid NOT NULL,
    code character varying(20) NOT NULL,
    description character varying(255),
    scope character varying(10) NOT NULL,
    program_id uuid,
    discount_type character varying(10) NOT NULL,
    discount_value numeric(10,2) NOT NULL,
    max_discount numeric(10,2),
    min_amount numeric(10,2),
    valid_from date NOT NULL,
    valid_to date,
    usage_limit integer,
    used_count integer DEFAULT 0 NOT NULL,
    active boolean DEFAULT true NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT coupon_check CHECK ((((discount_type)::text <> 'PERCENT'::text) OR (discount_value <= (100)::numeric))),
    CONSTRAINT coupon_check1 CHECK ((((scope)::text = 'PROGRAM'::text) OR (program_id IS NULL))),
    CONSTRAINT coupon_check2 CHECK (((valid_to IS NULL) OR (valid_to >= valid_from))),
    CONSTRAINT coupon_check3 CHECK (((usage_limit IS NULL) OR (used_count <= usage_limit))),
    CONSTRAINT coupon_code_check CHECK (((code)::text = upper((code)::text))),
    CONSTRAINT coupon_discount_type_check CHECK (((discount_type)::text = ANY ((ARRAY['PERCENT'::character varying, 'FLAT'::character varying])::text[]))),
    CONSTRAINT coupon_discount_value_check CHECK ((discount_value > (0)::numeric)),
    CONSTRAINT coupon_max_discount_check CHECK ((max_discount > (0)::numeric)),
    CONSTRAINT coupon_min_amount_check CHECK ((min_amount >= (0)::numeric)),
    CONSTRAINT coupon_scope_check CHECK (((scope)::text = ANY ((ARRAY['PROGRAM'::character varying, 'INVOICE'::character varying])::text[]))),
    CONSTRAINT coupon_usage_limit_check CHECK ((usage_limit > 0)),
    CONSTRAINT coupon_used_count_check CHECK ((used_count >= 0))
);


--
-- Name: coupon_redemption; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.coupon_redemption (
    id uuid NOT NULL,
    coupon_id uuid NOT NULL,
    member_id uuid NOT NULL,
    invoice_id uuid NOT NULL,
    status character varying(10) NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT coupon_redemption_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'CANCELLED'::character varying])::text[])))
);


--
-- Name: flyway_schema_history; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.flyway_schema_history (
    installed_rank integer NOT NULL,
    version character varying(50),
    description character varying(200) NOT NULL,
    type character varying(20) NOT NULL,
    script character varying(1000) NOT NULL,
    checksum integer,
    installed_by character varying(100) NOT NULL,
    installed_on timestamp without time zone DEFAULT now() NOT NULL,
    execution_time integer NOT NULL,
    success boolean NOT NULL
);


--
-- Name: invoice; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.invoice (
    id uuid NOT NULL,
    invoice_no character varying(30) NOT NULL,
    member_id uuid NOT NULL,
    subtotal numeric(10,2) NOT NULL,
    coupon_id uuid,
    coupon_discount numeric(10,2) DEFAULT 0 NOT NULL,
    manual_discount numeric(10,2) DEFAULT 0 NOT NULL,
    manual_discount_reason character varying(255),
    total numeric(10,2) NOT NULL,
    paid boolean DEFAULT false NOT NULL,
    paid_on date,
    payment_mode character varying(10),
    payment_note character varying(255),
    status character varying(10) NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT invoice_coupon_discount_check CHECK ((coupon_discount >= (0)::numeric)),
    CONSTRAINT invoice_manual_discount_check CHECK ((manual_discount >= (0)::numeric)),
    CONSTRAINT invoice_payment_mode_check CHECK (((payment_mode)::text = ANY ((ARRAY['CASH'::character varying, 'UPI'::character varying, 'CARD'::character varying, 'OTHER'::character varying])::text[]))),
    CONSTRAINT invoice_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'CANCELLED'::character varying])::text[]))),
    CONSTRAINT invoice_subtotal_check CHECK ((subtotal >= (0)::numeric)),
    CONSTRAINT invoice_total_check CHECK ((total >= (0)::numeric))
);


--
-- Name: invoice_item; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.invoice_item (
    id uuid NOT NULL,
    invoice_id uuid NOT NULL,
    membership_id uuid NOT NULL,
    description character varying(150) NOT NULL,
    amount numeric(10,2) NOT NULL,
    coupon_id uuid,
    discount numeric(10,2) DEFAULT 0 NOT NULL,
    line_total numeric(10,2) NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT invoice_item_amount_check CHECK ((amount >= (0)::numeric)),
    CONSTRAINT invoice_item_discount_check CHECK ((discount >= (0)::numeric)),
    CONSTRAINT invoice_item_line_total_check CHECK ((line_total >= (0)::numeric))
);


--
-- Name: membership; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.membership (
    id uuid NOT NULL,
    member_id uuid NOT NULL,
    plan_id uuid NOT NULL,
    trainer_id uuid,
    start_date date NOT NULL,
    end_date date NOT NULL,
    price numeric(10,2) NOT NULL,
    status character varying(10) NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT membership_check CHECK ((end_date >= start_date)),
    CONSTRAINT membership_price_check CHECK ((price >= (0)::numeric)),
    CONSTRAINT membership_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'EXPIRED'::character varying, 'CANCELLED'::character varying])::text[])))
);


--
-- Name: membership_plan; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.membership_plan (
    id uuid NOT NULL,
    program_id uuid NOT NULL,
    duration_type character varying(12) NOT NULL,
    duration_months smallint NOT NULL,
    price numeric(10,2) NOT NULL,
    description text,
    active boolean DEFAULT true NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT membership_plan_check CHECK (((((duration_type)::text = 'MONTHLY'::text) AND (duration_months = 1)) OR (((duration_type)::text = 'QUARTERLY'::text) AND (duration_months = 3)) OR (((duration_type)::text = 'HALF_YEARLY'::text) AND (duration_months = 6)) OR (((duration_type)::text = 'ANNUAL'::text) AND (duration_months = 12)))),
    CONSTRAINT membership_plan_duration_months_check CHECK ((duration_months = ANY (ARRAY[1, 3, 6, 12]))),
    CONSTRAINT membership_plan_duration_type_check CHECK (((duration_type)::text = ANY ((ARRAY['MONTHLY'::character varying, 'QUARTERLY'::character varying, 'HALF_YEARLY'::character varying, 'ANNUAL'::character varying])::text[]))),
    CONSTRAINT membership_plan_price_check CHECK ((price >= (0)::numeric))
);


--
-- Name: person_code_sequence; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.person_code_sequence (
    year smallint NOT NULL,
    last_value integer NOT NULL
);


--
-- Name: program; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.program (
    id uuid NOT NULL,
    name character varying(60) NOT NULL,
    description text,
    color character varying(10) NOT NULL,
    is_default boolean DEFAULT false NOT NULL,
    requires_trainer boolean DEFAULT false NOT NULL,
    active boolean DEFAULT true NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: user_photo; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.user_photo (
    id uuid NOT NULL,
    person_code character varying(6) NOT NULL,
    image_data bytea NOT NULL,
    content_type character varying(30) NOT NULL,
    size_bytes integer NOT NULL,
    is_current boolean DEFAULT true NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT user_photo_content_type_check CHECK (((content_type)::text = ANY ((ARRAY['image/jpeg'::character varying, 'image/png'::character varying])::text[])))
);


--
-- Name: users; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.users (
    id uuid NOT NULL,
    role character varying(10) NOT NULL,
    person_code character varying(6) NOT NULL,
    name_prefix character varying(5) NOT NULL,
    name character varying(100) NOT NULL,
    gender character varying(10) NOT NULL,
    blood_group character varying(3) NOT NULL,
    date_of_birth date NOT NULL,
    mobile character(10) NOT NULL,
    email character varying(120),
    door_no character varying(20),
    address_line1 character varying(150) NOT NULL,
    address_line2 character varying(150),
    landmark character varying(100),
    city character varying(60) NOT NULL,
    state character varying(60) NOT NULL,
    pincode character(6) NOT NULL,
    emergency_contact_name character varying(100) NOT NULL,
    emergency_contact_mobile character(10) NOT NULL,
    joining_date date NOT NULL,
    status character varying(10) DEFAULT 'ACTIVE'::character varying NOT NULL,
    occupation character varying(100),
    organization character varying(150),
    source_of_discovery text,
    referred_by_user_id uuid,
    referred_by_name character varying(100),
    specialization character varying(100),
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT users_blood_group_check CHECK (((blood_group)::text = ANY ((ARRAY['A+'::character varying, 'A-'::character varying, 'B+'::character varying, 'B-'::character varying, 'AB+'::character varying, 'AB-'::character varying, 'O+'::character varying, 'O-'::character varying])::text[]))),
    CONSTRAINT users_emergency_contact_mobile_check CHECK ((emergency_contact_mobile ~ '^[0-9]{10}$'::text)),
    CONSTRAINT users_gender_check CHECK (((gender)::text = ANY ((ARRAY['MALE'::character varying, 'FEMALE'::character varying, 'OTHER'::character varying])::text[]))),
    CONSTRAINT users_mobile_check CHECK ((mobile ~ '^[0-9]{10}$'::text)),
    CONSTRAINT users_name_prefix_check CHECK (((name_prefix)::text = ANY ((ARRAY['MR'::character varying, 'MRS'::character varying, 'MISS'::character varying, 'MS'::character varying])::text[]))),
    CONSTRAINT users_pincode_check CHECK ((pincode ~ '^[0-9]{6}$'::text)),
    CONSTRAINT users_role_check CHECK (((role)::text = ANY ((ARRAY['MEMBER'::character varying, 'STAFF'::character varying, 'TRAINER'::character varying])::text[]))),
    CONSTRAINT users_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'INACTIVE'::character varying])::text[])))
);


--
-- Name: coupon coupon_code_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.coupon
    ADD CONSTRAINT coupon_code_key UNIQUE (code);


--
-- Name: coupon coupon_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.coupon
    ADD CONSTRAINT coupon_pkey PRIMARY KEY (id);


--
-- Name: coupon_redemption coupon_redemption_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.coupon_redemption
    ADD CONSTRAINT coupon_redemption_pkey PRIMARY KEY (id);


--
-- Name: flyway_schema_history flyway_schema_history_pk; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.flyway_schema_history
    ADD CONSTRAINT flyway_schema_history_pk PRIMARY KEY (installed_rank);


--
-- Name: invoice_item invoice_item_membership_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.invoice_item
    ADD CONSTRAINT invoice_item_membership_id_key UNIQUE (membership_id);


--
-- Name: invoice_item invoice_item_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.invoice_item
    ADD CONSTRAINT invoice_item_pkey PRIMARY KEY (id);


--
-- Name: invoice invoice_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.invoice
    ADD CONSTRAINT invoice_pkey PRIMARY KEY (id);


--
-- Name: membership membership_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.membership
    ADD CONSTRAINT membership_pkey PRIMARY KEY (id);


--
-- Name: membership_plan membership_plan_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.membership_plan
    ADD CONSTRAINT membership_plan_pkey PRIMARY KEY (id);


--
-- Name: person_code_sequence person_code_sequence_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.person_code_sequence
    ADD CONSTRAINT person_code_sequence_pkey PRIMARY KEY (year);


--
-- Name: program program_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.program
    ADD CONSTRAINT program_pkey PRIMARY KEY (id);


--
-- Name: invoice uq_invoice_no; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.invoice
    ADD CONSTRAINT uq_invoice_no UNIQUE (invoice_no);


--
-- Name: user_photo user_photo_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_photo
    ADD CONSTRAINT user_photo_pkey PRIMARY KEY (id);


--
-- Name: users users_mobile_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_mobile_key UNIQUE (mobile);


--
-- Name: users users_person_code_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_person_code_key UNIQUE (person_code);


--
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- Name: flyway_schema_history_s_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX flyway_schema_history_s_idx ON public.flyway_schema_history USING btree (success);


--
-- Name: idx_invoice_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_invoice_created ON public.invoice USING btree (created_at DESC);


--
-- Name: idx_invoice_item_invoice; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_invoice_item_invoice ON public.invoice_item USING btree (invoice_id);


--
-- Name: idx_invoice_member; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_invoice_member ON public.invoice USING btree (member_id);


--
-- Name: idx_invoice_paid_on; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_invoice_paid_on ON public.invoice USING btree (paid_on) WHERE paid;


--
-- Name: idx_invoice_status_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_invoice_status_created ON public.invoice USING btree (status, created_at);


--
-- Name: idx_membership_member; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_membership_member ON public.membership USING btree (member_id);


--
-- Name: idx_membership_status_end; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_membership_status_end ON public.membership USING btree (status, end_date);


--
-- Name: idx_plan_program; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_plan_program ON public.membership_plan USING btree (program_id);


--
-- Name: idx_user_photo_person_code; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_photo_person_code ON public.user_photo USING btree (person_code);


--
-- Name: idx_users_created_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_users_created_at ON public.users USING btree (created_at DESC);


--
-- Name: idx_users_name_lower; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_users_name_lower ON public.users USING btree (lower((name)::text));


--
-- Name: idx_users_role; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_users_role ON public.users USING btree (role);


--
-- Name: uq_coupon_member_active; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_coupon_member_active ON public.coupon_redemption USING btree (coupon_id, member_id) WHERE ((status)::text = 'ACTIVE'::text);


--
-- Name: uq_plan_active_duration; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_plan_active_duration ON public.membership_plan USING btree (program_id, duration_type) WHERE active;


--
-- Name: uq_program_default; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_program_default ON public.program USING btree (is_default) WHERE is_default;


--
-- Name: uq_program_name; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_program_name ON public.program USING btree (lower((name)::text));


--
-- Name: uq_user_photo_current; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_user_photo_current ON public.user_photo USING btree (person_code) WHERE is_current;


--
-- Name: coupon coupon_program_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.coupon
    ADD CONSTRAINT coupon_program_id_fkey FOREIGN KEY (program_id) REFERENCES public.program(id);


--
-- Name: coupon_redemption coupon_redemption_coupon_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.coupon_redemption
    ADD CONSTRAINT coupon_redemption_coupon_id_fkey FOREIGN KEY (coupon_id) REFERENCES public.coupon(id);


--
-- Name: coupon_redemption coupon_redemption_invoice_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.coupon_redemption
    ADD CONSTRAINT coupon_redemption_invoice_id_fkey FOREIGN KEY (invoice_id) REFERENCES public.invoice(id);


--
-- Name: coupon_redemption coupon_redemption_member_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.coupon_redemption
    ADD CONSTRAINT coupon_redemption_member_id_fkey FOREIGN KEY (member_id) REFERENCES public.users(id);


--
-- Name: invoice invoice_coupon_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.invoice
    ADD CONSTRAINT invoice_coupon_id_fkey FOREIGN KEY (coupon_id) REFERENCES public.coupon(id);


--
-- Name: invoice_item invoice_item_coupon_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.invoice_item
    ADD CONSTRAINT invoice_item_coupon_id_fkey FOREIGN KEY (coupon_id) REFERENCES public.coupon(id);


--
-- Name: invoice_item invoice_item_invoice_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.invoice_item
    ADD CONSTRAINT invoice_item_invoice_id_fkey FOREIGN KEY (invoice_id) REFERENCES public.invoice(id);


--
-- Name: invoice_item invoice_item_membership_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.invoice_item
    ADD CONSTRAINT invoice_item_membership_id_fkey FOREIGN KEY (membership_id) REFERENCES public.membership(id);


--
-- Name: invoice invoice_member_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.invoice
    ADD CONSTRAINT invoice_member_id_fkey FOREIGN KEY (member_id) REFERENCES public.users(id);


--
-- Name: membership membership_member_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.membership
    ADD CONSTRAINT membership_member_id_fkey FOREIGN KEY (member_id) REFERENCES public.users(id);


--
-- Name: membership membership_plan_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.membership
    ADD CONSTRAINT membership_plan_id_fkey FOREIGN KEY (plan_id) REFERENCES public.membership_plan(id);


--
-- Name: membership_plan membership_plan_program_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.membership_plan
    ADD CONSTRAINT membership_plan_program_id_fkey FOREIGN KEY (program_id) REFERENCES public.program(id);


--
-- Name: membership membership_trainer_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.membership
    ADD CONSTRAINT membership_trainer_id_fkey FOREIGN KEY (trainer_id) REFERENCES public.users(id);


--
-- Name: user_photo user_photo_person_code_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_photo
    ADD CONSTRAINT user_photo_person_code_fkey FOREIGN KEY (person_code) REFERENCES public.users(person_code);


--
-- Name: users users_referred_by_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_referred_by_user_id_fkey FOREIGN KEY (referred_by_user_id) REFERENCES public.users(id);


--
-- PostgreSQL database dump complete
--


