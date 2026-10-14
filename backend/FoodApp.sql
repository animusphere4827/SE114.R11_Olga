--
-- PostgreSQL database dump
--

\restrict xylnfbCgm5no7KUKggAhxz9Im7yiXmcK3EomfzkFwzpFcGD5Umy1kcfaz5mr8hV

-- Dumped from database version 18.3
-- Dumped by pg_dump version 18.3

-- Started on 2026-10-10 19:18:45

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
-- TOC entry 229 (class 1259 OID 16548)
-- Name: cart_items; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.cart_items (
    cart_id bigint NOT NULL,
    food_item_id bigint NOT NULL,
    quantity integer NOT NULL,
    CONSTRAINT cart_items_quantity_check CHECK ((quantity > 0))
);


ALTER TABLE public.cart_items OWNER TO postgres;

--
-- TOC entry 228 (class 1259 OID 16526)
-- Name: carts; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.carts (
    cart_id bigint NOT NULL,
    user_id bigint NOT NULL,
    restaurant_id bigint NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.carts OWNER TO postgres;

--
-- TOC entry 227 (class 1259 OID 16525)
-- Name: carts_cart_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.carts ALTER COLUMN cart_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.carts_cart_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 241 (class 1259 OID 16699)
-- Name: device_tokens; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.device_tokens (
    device_token_id bigint NOT NULL,
    user_id bigint NOT NULL,
    device_token text NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.device_tokens OWNER TO postgres;

--
-- TOC entry 240 (class 1259 OID 16698)
-- Name: device_tokens_device_token_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.device_tokens ALTER COLUMN device_token_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.device_tokens_device_token_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 224 (class 1259 OID 16485)
-- Name: food_categories; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.food_categories (
    category_id bigint NOT NULL,
    name character varying(100) NOT NULL
);


ALTER TABLE public.food_categories OWNER TO postgres;

--
-- TOC entry 223 (class 1259 OID 16484)
-- Name: food_categories_category_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.food_categories ALTER COLUMN category_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.food_categories_category_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 226 (class 1259 OID 16495)
-- Name: food_items; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.food_items (
    food_item_id bigint NOT NULL,
    restaurant_id bigint NOT NULL,
    category_id bigint NOT NULL,
    name character varying(150) NOT NULL,
    description text,
    price numeric(12,2) NOT NULL,
    sold_amount integer DEFAULT 0 NOT NULL,
    available boolean DEFAULT true NOT NULL,
    image_url text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT food_items_price_check CHECK ((price >= (0)::numeric)),
    CONSTRAINT food_items_sold_amount_check CHECK ((sold_amount >= 0))
);


ALTER TABLE public.food_items OWNER TO postgres;

--
-- TOC entry 225 (class 1259 OID 16494)
-- Name: food_items_food_item_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.food_items ALTER COLUMN food_item_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.food_items_food_item_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 239 (class 1259 OID 16678)
-- Name: notifications; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.notifications (
    notification_id bigint NOT NULL,
    user_id bigint NOT NULL,
    title character varying(200) NOT NULL,
    content text NOT NULL,
    is_read boolean DEFAULT false NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.notifications OWNER TO postgres;

--
-- TOC entry 238 (class 1259 OID 16677)
-- Name: notifications_notification_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.notifications ALTER COLUMN notification_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.notifications_notification_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 243 (class 1259 OID 16719)
-- Name: order_status_history; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.order_status_history (
    history_id bigint NOT NULL,
    shipping_info_id bigint NOT NULL,
    old_status character varying(20),
    new_status character varying(20) NOT NULL,
    changed_by bigint,
    changed_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT order_status_history_new_status_check CHECK (((new_status)::text = ANY ((ARRAY['Pending'::character varying, 'Approved'::character varying, 'Delivering'::character varying, 'Delivered'::character varying, 'Completed'::character varying])::text[])))
);


ALTER TABLE public.order_status_history OWNER TO postgres;

--
-- TOC entry 242 (class 1259 OID 16718)
-- Name: order_status_history_history_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.order_status_history ALTER COLUMN history_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.order_status_history_history_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 235 (class 1259 OID 16627)
-- Name: payments; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.payments (
    payment_id bigint NOT NULL,
    shipping_info_id bigint NOT NULL,
    method character varying(20) NOT NULL,
    amount numeric(12,2) NOT NULL,
    status character varying(20) DEFAULT 'Pending'::character varying NOT NULL,
    provider_transaction_id character varying(150),
    paid_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT payments_amount_check CHECK ((amount >= (0)::numeric)),
    CONSTRAINT payments_method_check CHECK (((method)::text = ANY ((ARRAY['Cash'::character varying, 'ZaloPay'::character varying])::text[]))),
    CONSTRAINT payments_status_check CHECK (((status)::text = ANY ((ARRAY['Pending'::character varying, 'Succeeded'::character varying, 'Failed'::character varying, 'Refunded'::character varying])::text[])))
);


ALTER TABLE public.payments OWNER TO postgres;

--
-- TOC entry 234 (class 1259 OID 16626)
-- Name: payments_payment_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.payments ALTER COLUMN payment_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.payments_payment_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 237 (class 1259 OID 16651)
-- Name: ratings; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.ratings (
    rating_id bigint NOT NULL,
    shipping_info_id bigint NOT NULL,
    user_id bigint NOT NULL,
    star smallint NOT NULL,
    comment text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT ratings_star_check CHECK (((star >= 1) AND (star <= 5)))
);


ALTER TABLE public.ratings OWNER TO postgres;

--
-- TOC entry 236 (class 1259 OID 16650)
-- Name: ratings_rating_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.ratings ALTER COLUMN rating_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.ratings_rating_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 222 (class 1259 OID 16465)
-- Name: restaurants; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.restaurants (
    restaurant_id bigint NOT NULL,
    owner_user_id bigint NOT NULL,
    name character varying(150) NOT NULL,
    image_url text,
    address text,
    latitude numeric(10,7),
    longitude numeric(10,7),
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.restaurants OWNER TO postgres;

--
-- TOC entry 221 (class 1259 OID 16464)
-- Name: restaurants_restaurant_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.restaurants ALTER COLUMN restaurant_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.restaurants_restaurant_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 231 (class 1259 OID 16568)
-- Name: shipping_info; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.shipping_info (
    shipping_info_id bigint NOT NULL,
    user_id bigint NOT NULL,
    restaurant_id bigint NOT NULL,
    order_time timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    arrived_time timestamp with time zone,
    total_price numeric(12,2) NOT NULL,
    user_note text,
    status character varying(20) DEFAULT 'Pending'::character varying NOT NULL,
    payment_method character varying(20) NOT NULL,
    address_name text NOT NULL,
    latitude numeric(10,7),
    longitude numeric(10,7),
    CONSTRAINT shipping_info_payment_method_check CHECK (((payment_method)::text = ANY ((ARRAY['Cash'::character varying, 'ZaloPay'::character varying])::text[]))),
    CONSTRAINT shipping_info_status_check CHECK (((status)::text = ANY ((ARRAY['Pending'::character varying, 'Approved'::character varying, 'Delivering'::character varying, 'Delivered'::character varying, 'Completed'::character varying])::text[]))),
    CONSTRAINT shipping_info_total_price_check CHECK ((total_price >= (0)::numeric))
);


ALTER TABLE public.shipping_info OWNER TO postgres;

--
-- TOC entry 233 (class 1259 OID 16599)
-- Name: shipping_info_details; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.shipping_info_details (
    detail_id bigint NOT NULL,
    shipping_info_id bigint NOT NULL,
    food_item_id bigint NOT NULL,
    food_name_snapshot character varying(150) NOT NULL,
    quantity integer NOT NULL,
    unit_price numeric(12,2) NOT NULL,
    line_total numeric(12,2) NOT NULL,
    CONSTRAINT shipping_info_details_line_total_check CHECK ((line_total >= (0)::numeric)),
    CONSTRAINT shipping_info_details_quantity_check CHECK ((quantity > 0)),
    CONSTRAINT shipping_info_details_unit_price_check CHECK ((unit_price >= (0)::numeric))
);


ALTER TABLE public.shipping_info_details OWNER TO postgres;

--
-- TOC entry 232 (class 1259 OID 16598)
-- Name: shipping_info_details_detail_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.shipping_info_details ALTER COLUMN detail_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.shipping_info_details_detail_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 230 (class 1259 OID 16567)
-- Name: shipping_info_shipping_info_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.shipping_info ALTER COLUMN shipping_info_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.shipping_info_shipping_info_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 220 (class 1259 OID 16447)
-- Name: users; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.users (
    user_id bigint NOT NULL,
    phone_number character varying(20) NOT NULL,
    password_hash text NOT NULL,
    full_name character varying(100) NOT NULL,
    role character varying(20) NOT NULL,
    profile_image_url text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT users_role_check CHECK (((role)::text = ANY ((ARRAY['User'::character varying, 'Owner'::character varying, 'Admin'::character varying])::text[])))
);


ALTER TABLE public.users OWNER TO postgres;

--
-- TOC entry 219 (class 1259 OID 16446)
-- Name: users_user_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.users ALTER COLUMN user_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.users_user_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 5168 (class 0 OID 16548)
-- Dependencies: 229
-- Data for Name: cart_items; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.cart_items (cart_id, food_item_id, quantity) FROM stdin;
\.


--
-- TOC entry 5167 (class 0 OID 16526)
-- Dependencies: 228
-- Data for Name: carts; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.carts (cart_id, user_id, restaurant_id, created_at) FROM stdin;
\.


--
-- TOC entry 5180 (class 0 OID 16699)
-- Dependencies: 241
-- Data for Name: device_tokens; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.device_tokens (device_token_id, user_id, device_token, created_at) FROM stdin;
\.


--
-- TOC entry 5163 (class 0 OID 16485)
-- Dependencies: 224
-- Data for Name: food_categories; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.food_categories (category_id, name) FROM stdin;
1	Mon chinh
2	Do uong
\.


--
-- TOC entry 5165 (class 0 OID 16495)
-- Dependencies: 226
-- Data for Name: food_items; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.food_items (food_item_id, restaurant_id, category_id, name, description, price, sold_amount, available, image_url, created_at) FROM stdin;
1	1	1	Com ga demo	Mon an thu nghiem	45000.00	0	t	\N	2026-10-10 17:59:19.872288+07
2	1	2	Tra tac demo	Do uong thu nghiem	20000.00	0	t	\N	2026-10-10 17:59:19.872288+07
\.


--
-- TOC entry 5178 (class 0 OID 16678)
-- Dependencies: 239
-- Data for Name: notifications; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.notifications (notification_id, user_id, title, content, is_read, created_at) FROM stdin;
\.


--
-- TOC entry 5182 (class 0 OID 16719)
-- Dependencies: 243
-- Data for Name: order_status_history; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.order_status_history (history_id, shipping_info_id, old_status, new_status, changed_by, changed_at) FROM stdin;
\.


--
-- TOC entry 5174 (class 0 OID 16627)
-- Dependencies: 235
-- Data for Name: payments; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.payments (payment_id, shipping_info_id, method, amount, status, provider_transaction_id, paid_at, created_at) FROM stdin;
\.


--
-- TOC entry 5176 (class 0 OID 16651)
-- Dependencies: 237
-- Data for Name: ratings; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.ratings (rating_id, shipping_info_id, user_id, star, comment, created_at) FROM stdin;
\.


--
-- TOC entry 5161 (class 0 OID 16465)
-- Dependencies: 222
-- Data for Name: restaurants; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.restaurants (restaurant_id, owner_user_id, name, image_url, address, latitude, longitude, created_at) FROM stdin;
1	1	WhatTheFood Demo	\N	Dia chi mau	\N	\N	2026-10-10 17:59:19.872288+07
\.


--
-- TOC entry 5170 (class 0 OID 16568)
-- Dependencies: 231
-- Data for Name: shipping_info; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.shipping_info (shipping_info_id, user_id, restaurant_id, order_time, arrived_time, total_price, user_note, status, payment_method, address_name, latitude, longitude) FROM stdin;
\.


--
-- TOC entry 5172 (class 0 OID 16599)
-- Dependencies: 233
-- Data for Name: shipping_info_details; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.shipping_info_details (detail_id, shipping_info_id, food_item_id, food_name_snapshot, quantity, unit_price, line_total) FROM stdin;
\.


--
-- TOC entry 5159 (class 0 OID 16447)
-- Dependencies: 220
-- Data for Name: users; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.users (user_id, phone_number, password_hash, full_name, role, profile_image_url, created_at) FROM stdin;
1	0900000001	DEMO_HASH_NOT_FOR_LOGIN	Chu quan mau	Owner	\N	2026-10-10 17:59:19.872288+07
\.


--
-- TOC entry 5188 (class 0 OID 0)
-- Dependencies: 227
-- Name: carts_cart_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.carts_cart_id_seq', 1, false);


--
-- TOC entry 5189 (class 0 OID 0)
-- Dependencies: 240
-- Name: device_tokens_device_token_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.device_tokens_device_token_id_seq', 1, false);


--
-- TOC entry 5190 (class 0 OID 0)
-- Dependencies: 223
-- Name: food_categories_category_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.food_categories_category_id_seq', 2, true);


--
-- TOC entry 5191 (class 0 OID 0)
-- Dependencies: 225
-- Name: food_items_food_item_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.food_items_food_item_id_seq', 2, true);


--
-- TOC entry 5192 (class 0 OID 0)
-- Dependencies: 238
-- Name: notifications_notification_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.notifications_notification_id_seq', 1, false);


--
-- TOC entry 5193 (class 0 OID 0)
-- Dependencies: 242
-- Name: order_status_history_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.order_status_history_history_id_seq', 1, false);


--
-- TOC entry 5194 (class 0 OID 0)
-- Dependencies: 234
-- Name: payments_payment_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.payments_payment_id_seq', 1, false);


--
-- TOC entry 5195 (class 0 OID 0)
-- Dependencies: 236
-- Name: ratings_rating_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.ratings_rating_id_seq', 1, false);


--
-- TOC entry 5196 (class 0 OID 0)
-- Dependencies: 221
-- Name: restaurants_restaurant_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.restaurants_restaurant_id_seq', 1, true);


--
-- TOC entry 5197 (class 0 OID 0)
-- Dependencies: 232
-- Name: shipping_info_details_detail_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.shipping_info_details_detail_id_seq', 1, false);


--
-- TOC entry 5198 (class 0 OID 0)
-- Dependencies: 230
-- Name: shipping_info_shipping_info_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.shipping_info_shipping_info_id_seq', 1, false);


--
-- TOC entry 5199 (class 0 OID 0)
-- Dependencies: 219
-- Name: users_user_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.users_user_id_seq', 1, true);


--
-- TOC entry 4966 (class 2606 OID 16556)
-- Name: cart_items cart_items_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.cart_items
    ADD CONSTRAINT cart_items_pkey PRIMARY KEY (cart_id, food_item_id);


--
-- TOC entry 4962 (class 2606 OID 16535)
-- Name: carts carts_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.carts
    ADD CONSTRAINT carts_pkey PRIMARY KEY (cart_id);


--
-- TOC entry 4964 (class 2606 OID 16537)
-- Name: carts carts_user_id_restaurant_id_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.carts
    ADD CONSTRAINT carts_user_id_restaurant_id_key UNIQUE (user_id, restaurant_id);


--
-- TOC entry 4988 (class 2606 OID 16712)
-- Name: device_tokens device_tokens_device_token_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.device_tokens
    ADD CONSTRAINT device_tokens_device_token_key UNIQUE (device_token);


--
-- TOC entry 4990 (class 2606 OID 16710)
-- Name: device_tokens device_tokens_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.device_tokens
    ADD CONSTRAINT device_tokens_pkey PRIMARY KEY (device_token_id);


--
-- TOC entry 4954 (class 2606 OID 16493)
-- Name: food_categories food_categories_name_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.food_categories
    ADD CONSTRAINT food_categories_name_key UNIQUE (name);


--
-- TOC entry 4956 (class 2606 OID 16491)
-- Name: food_categories food_categories_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.food_categories
    ADD CONSTRAINT food_categories_pkey PRIMARY KEY (category_id);


--
-- TOC entry 4958 (class 2606 OID 16514)
-- Name: food_items food_items_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.food_items
    ADD CONSTRAINT food_items_pkey PRIMARY KEY (food_item_id);


--
-- TOC entry 4986 (class 2606 OID 16692)
-- Name: notifications notifications_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_pkey PRIMARY KEY (notification_id);


--
-- TOC entry 4992 (class 2606 OID 16729)
-- Name: order_status_history order_status_history_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.order_status_history
    ADD CONSTRAINT order_status_history_pkey PRIMARY KEY (history_id);


--
-- TOC entry 4977 (class 2606 OID 16642)
-- Name: payments payments_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_pkey PRIMARY KEY (payment_id);


--
-- TOC entry 4979 (class 2606 OID 16644)
-- Name: payments payments_shipping_info_id_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_shipping_info_id_key UNIQUE (shipping_info_id);


--
-- TOC entry 4981 (class 2606 OID 16664)
-- Name: ratings ratings_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.ratings
    ADD CONSTRAINT ratings_pkey PRIMARY KEY (rating_id);


--
-- TOC entry 4983 (class 2606 OID 16666)
-- Name: ratings ratings_shipping_info_id_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.ratings
    ADD CONSTRAINT ratings_shipping_info_id_key UNIQUE (shipping_info_id);


--
-- TOC entry 4950 (class 2606 OID 16478)
-- Name: restaurants restaurants_owner_user_id_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.restaurants
    ADD CONSTRAINT restaurants_owner_user_id_key UNIQUE (owner_user_id);


--
-- TOC entry 4952 (class 2606 OID 16476)
-- Name: restaurants restaurants_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.restaurants
    ADD CONSTRAINT restaurants_pkey PRIMARY KEY (restaurant_id);


--
-- TOC entry 4973 (class 2606 OID 16613)
-- Name: shipping_info_details shipping_info_details_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.shipping_info_details
    ADD CONSTRAINT shipping_info_details_pkey PRIMARY KEY (detail_id);


--
-- TOC entry 4975 (class 2606 OID 16615)
-- Name: shipping_info_details shipping_info_details_shipping_info_id_food_item_id_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.shipping_info_details
    ADD CONSTRAINT shipping_info_details_shipping_info_id_food_item_id_key UNIQUE (shipping_info_id, food_item_id);


--
-- TOC entry 4970 (class 2606 OID 16587)
-- Name: shipping_info shipping_info_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.shipping_info
    ADD CONSTRAINT shipping_info_pkey PRIMARY KEY (shipping_info_id);


--
-- TOC entry 4946 (class 2606 OID 16463)
-- Name: users users_phone_number_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_phone_number_key UNIQUE (phone_number);


--
-- TOC entry 4948 (class 2606 OID 16461)
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (user_id);


--
-- TOC entry 4959 (class 1259 OID 16741)
-- Name: idx_food_items_category; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_food_items_category ON public.food_items USING btree (category_id);


--
-- TOC entry 4960 (class 1259 OID 16740)
-- Name: idx_food_items_restaurant; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_food_items_restaurant ON public.food_items USING btree (restaurant_id);


--
-- TOC entry 4984 (class 1259 OID 16744)
-- Name: idx_notifications_user_time; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_notifications_user_time ON public.notifications USING btree (user_id, created_at DESC);


--
-- TOC entry 4971 (class 1259 OID 16745)
-- Name: idx_shipping_details_food; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_shipping_details_food ON public.shipping_info_details USING btree (food_item_id);


--
-- TOC entry 4967 (class 1259 OID 16743)
-- Name: idx_shipping_info_restaurant_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_shipping_info_restaurant_status ON public.shipping_info USING btree (restaurant_id, status);


--
-- TOC entry 4968 (class 1259 OID 16742)
-- Name: idx_shipping_info_user_time; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_shipping_info_user_time ON public.shipping_info USING btree (user_id, order_time DESC);


--
-- TOC entry 4998 (class 2606 OID 16557)
-- Name: cart_items cart_items_cart_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.cart_items
    ADD CONSTRAINT cart_items_cart_id_fkey FOREIGN KEY (cart_id) REFERENCES public.carts(cart_id) ON DELETE CASCADE;


--
-- TOC entry 4999 (class 2606 OID 16562)
-- Name: cart_items cart_items_food_item_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.cart_items
    ADD CONSTRAINT cart_items_food_item_id_fkey FOREIGN KEY (food_item_id) REFERENCES public.food_items(food_item_id) ON DELETE CASCADE;


--
-- TOC entry 4996 (class 2606 OID 16543)
-- Name: carts carts_restaurant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.carts
    ADD CONSTRAINT carts_restaurant_id_fkey FOREIGN KEY (restaurant_id) REFERENCES public.restaurants(restaurant_id) ON DELETE CASCADE;


--
-- TOC entry 4997 (class 2606 OID 16538)
-- Name: carts carts_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.carts
    ADD CONSTRAINT carts_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id) ON DELETE CASCADE;


--
-- TOC entry 5008 (class 2606 OID 16713)
-- Name: device_tokens device_tokens_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.device_tokens
    ADD CONSTRAINT device_tokens_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id) ON DELETE CASCADE;


--
-- TOC entry 4994 (class 2606 OID 16520)
-- Name: food_items food_items_category_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.food_items
    ADD CONSTRAINT food_items_category_id_fkey FOREIGN KEY (category_id) REFERENCES public.food_categories(category_id) ON DELETE RESTRICT;


--
-- TOC entry 4995 (class 2606 OID 16515)
-- Name: food_items food_items_restaurant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.food_items
    ADD CONSTRAINT food_items_restaurant_id_fkey FOREIGN KEY (restaurant_id) REFERENCES public.restaurants(restaurant_id) ON DELETE RESTRICT;


--
-- TOC entry 5007 (class 2606 OID 16693)
-- Name: notifications notifications_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id) ON DELETE CASCADE;


--
-- TOC entry 5009 (class 2606 OID 16735)
-- Name: order_status_history order_status_history_changed_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.order_status_history
    ADD CONSTRAINT order_status_history_changed_by_fkey FOREIGN KEY (changed_by) REFERENCES public.users(user_id) ON DELETE SET NULL;


--
-- TOC entry 5010 (class 2606 OID 16730)
-- Name: order_status_history order_status_history_shipping_info_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.order_status_history
    ADD CONSTRAINT order_status_history_shipping_info_id_fkey FOREIGN KEY (shipping_info_id) REFERENCES public.shipping_info(shipping_info_id) ON DELETE CASCADE;


--
-- TOC entry 5004 (class 2606 OID 16645)
-- Name: payments payments_shipping_info_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_shipping_info_id_fkey FOREIGN KEY (shipping_info_id) REFERENCES public.shipping_info(shipping_info_id) ON DELETE RESTRICT;


--
-- TOC entry 5005 (class 2606 OID 16667)
-- Name: ratings ratings_shipping_info_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.ratings
    ADD CONSTRAINT ratings_shipping_info_id_fkey FOREIGN KEY (shipping_info_id) REFERENCES public.shipping_info(shipping_info_id) ON DELETE RESTRICT;


--
-- TOC entry 5006 (class 2606 OID 16672)
-- Name: ratings ratings_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.ratings
    ADD CONSTRAINT ratings_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id) ON DELETE RESTRICT;


--
-- TOC entry 4993 (class 2606 OID 16479)
-- Name: restaurants restaurants_owner_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.restaurants
    ADD CONSTRAINT restaurants_owner_user_id_fkey FOREIGN KEY (owner_user_id) REFERENCES public.users(user_id) ON DELETE RESTRICT;


--
-- TOC entry 5002 (class 2606 OID 16621)
-- Name: shipping_info_details shipping_info_details_food_item_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.shipping_info_details
    ADD CONSTRAINT shipping_info_details_food_item_id_fkey FOREIGN KEY (food_item_id) REFERENCES public.food_items(food_item_id) ON DELETE RESTRICT;


--
-- TOC entry 5003 (class 2606 OID 16616)
-- Name: shipping_info_details shipping_info_details_shipping_info_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.shipping_info_details
    ADD CONSTRAINT shipping_info_details_shipping_info_id_fkey FOREIGN KEY (shipping_info_id) REFERENCES public.shipping_info(shipping_info_id) ON DELETE CASCADE;


--
-- TOC entry 5000 (class 2606 OID 16593)
-- Name: shipping_info shipping_info_restaurant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.shipping_info
    ADD CONSTRAINT shipping_info_restaurant_id_fkey FOREIGN KEY (restaurant_id) REFERENCES public.restaurants(restaurant_id) ON DELETE RESTRICT;


--
-- TOC entry 5001 (class 2606 OID 16588)
-- Name: shipping_info shipping_info_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.shipping_info
    ADD CONSTRAINT shipping_info_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id) ON DELETE RESTRICT;


-- Completed on 2026-10-10 19:18:45

--
-- PostgreSQL database dump complete
--

\unrestrict xylnfbCgm5no7KUKggAhxz9Im7yiXmcK3EomfzkFwzpFcGD5Umy1kcfaz5mr8hV

