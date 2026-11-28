-- public.medicine_categories definition

-- Drop table

-- DROP TABLE public.medicine_categories;

CREATE TABLE public.medicine_categories (
                                            category_id uuid DEFAULT gen_random_uuid() NOT NULL,
                                            category_name varchar(100) NOT NULL,
                                            description varchar(255) NULL,
                                            CONSTRAINT medicine_categories_category_name_key UNIQUE (category_name),
                                            CONSTRAINT medicine_categories_pkey PRIMARY KEY (category_id)
);


-- public.roles definition

-- Drop table

-- DROP TABLE public.roles;

CREATE TABLE public.roles (
                              role_id uuid DEFAULT gen_random_uuid() NOT NULL,
                              role_name varchar(50) NOT NULL,
                              description varchar(255) NULL,
                              CONSTRAINT roles_pkey PRIMARY KEY (role_id),
                              CONSTRAINT roles_role_name_key UNIQUE (role_name));


-- public.suppliers definition

-- Drop table

-- DROP TABLE public.suppliers;

CREATE TABLE public.suppliers (
                                  supplier_id uuid DEFAULT gen_random_uuid() NOT NULL,
                                  supplier_name varchar(200) NOT NULL,
                                  contact_person varchar(150) NULL,
                                  email varchar(150) NULL,
                                  phone varchar(30) NULL,
                                  address text NULL,
                                  status varchar(30) DEFAULT 'ACTIVE'::character varying NULL,
                                  created_at timestamp DEFAULT CURRENT_TIMESTAMP NULL,
                                  CONSTRAINT suppliers_pkey PRIMARY KEY (supplier_id));


-- public.medicines definition

-- Drop table

-- DROP TABLE public.medicines;

CREATE TABLE public.medicines (
                                  medicine_id uuid DEFAULT gen_random_uuid() NOT NULL,
                                  category_id uuid NOT NULL,
                                  medicine_name varchar(200) NOT NULL,
                                  generic_name varchar(200) NULL,
                                  barcode varchar(100) NULL,
                                  unit varchar(50) NULL,
                                  reorder_level int4 DEFAULT 0 NULL,
                                  status varchar(30) DEFAULT 'ACTIVE'::character varying NULL,
                                  created_at timestamp DEFAULT CURRENT_TIMESTAMP NULL,
                                  updated_at timestamp DEFAULT CURRENT_TIMESTAMP NULL,
                                  CONSTRAINT medicines_barcode_key UNIQUE (barcode),
                                  CONSTRAINT medicines_pkey PRIMARY KEY (medicine_id),
                                  CONSTRAINT fk_medicine_category FOREIGN KEY (category_id) REFERENCES public.medicine_categories(category_id)
);


-- public.users definition

-- Drop table

-- DROP TABLE public.users;

CREATE TABLE public.users (
                              user_id uuid DEFAULT gen_random_uuid() NOT NULL,
                              role_id uuid NOT NULL,
                              username varchar(50) NOT NULL,
                              password_hash varchar(255) NOT NULL,
                              first_name varchar(100) NULL,
                              last_name varchar(100) NULL,
                              email varchar(150) NULL,
                              phone varchar(30) NULL,
                              status varchar(30) DEFAULT 'ACTIVE'::character varying NULL,
                              created_at timestamp DEFAULT CURRENT_TIMESTAMP NULL,
                              updated_at timestamp DEFAULT CURRENT_TIMESTAMP NULL,
                              CONSTRAINT users_email_key UNIQUE (email),
                              CONSTRAINT users_pkey PRIMARY KEY (user_id),
                              CONSTRAINT users_username_key UNIQUE (username),
                              CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES public.roles(role_id)
);


-- public.audit_logs definition

-- Drop table

-- DROP TABLE public.audit_logs;

CREATE TABLE public.audit_logs (
                                   audit_log_id uuid DEFAULT gen_random_uuid() NOT NULL,
                                   user_id uuid NULL,
                                   "action" varchar(100) NOT NULL,
                                   entity_name varchar(100) NOT NULL,
                                   entity_id uuid NULL,
                                   old_value jsonb NULL,
                                   new_value jsonb NULL,
                                   created_at timestamp DEFAULT CURRENT_TIMESTAMP NULL,
                                   details text NULL,
                                   CONSTRAINT audit_logs_pkey PRIMARY KEY (audit_log_id),
                                   CONSTRAINT fk_audit_user FOREIGN KEY (user_id) REFERENCES public.users(user_id)
);


-- public.grns definition

-- Drop table

-- DROP TABLE public.grns;

CREATE TABLE public.grns (
                             grn_id uuid DEFAULT gen_random_uuid() NOT NULL,
                             grn_number varchar(100) NOT NULL,
                             supplier_id uuid NOT NULL,
                             received_by uuid NOT NULL,
                             supplier_invoice_no varchar(100) NULL,
                             received_date timestamp DEFAULT CURRENT_TIMESTAMP NULL,
                             total_amount numeric(12, 2) DEFAULT 0 NULL,
                             status varchar(30) DEFAULT 'RECEIVED'::character varying NULL,
                             created_at timestamp DEFAULT CURRENT_TIMESTAMP NULL,
                             CONSTRAINT grns_grn_number_key UNIQUE (grn_number),
                             CONSTRAINT grns_pkey PRIMARY KEY (grn_id),
                             CONSTRAINT fk_grn_received_by FOREIGN KEY (received_by) REFERENCES public.users(user_id),
                             CONSTRAINT fk_grn_supplier FOREIGN KEY (supplier_id) REFERENCES public.suppliers(supplier_id)
);


-- public.medicine_batches definition

-- Drop table

-- DROP TABLE public.medicine_batches;

CREATE TABLE public.medicine_batches (
                                         batch_id uuid DEFAULT gen_random_uuid() NOT NULL,
                                         medicine_id uuid NOT NULL,
                                         batch_number varchar(100) NOT NULL,
                                         expiry_date date NOT NULL,
                                         purchase_price numeric(12, 2) NOT NULL,
                                         selling_price numeric(12, 2) NOT NULL,
                                         quantity_received int4 NOT NULL,
                                         quantity_available int4 NOT NULL,
                                         created_at timestamp DEFAULT CURRENT_TIMESTAMP NULL,
                                         CONSTRAINT medicine_batches_pkey PRIMARY KEY (batch_id),
                                         CONSTRAINT unique_medicine_batch UNIQUE (medicine_id, batch_number),
                                         CONSTRAINT fk_batch_medicine FOREIGN KEY (medicine_id) REFERENCES public.medicines(medicine_id)
);


-- public.password_reset_tokens definition

-- Drop table

-- DROP TABLE public.password_reset_tokens;

CREATE TABLE public.password_reset_tokens (
                                              token_id uuid DEFAULT gen_random_uuid() NOT NULL,
                                              user_id uuid NOT NULL,
                                              token_hash varchar(64) NOT NULL,
                                              expires_at timestamp NOT NULL,
                                              used bool DEFAULT false NOT NULL,
                                              created_at timestamp DEFAULT CURRENT_TIMESTAMP NOT NULL,
                                              CONSTRAINT password_reset_tokens_pkey PRIMARY KEY (token_id),
                                              CONSTRAINT password_reset_tokens_token_hash_key UNIQUE (token_hash),
                                              CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id) REFERENCES public.users(user_id)
);


-- public.purchase_orders definition

-- Drop table

-- DROP TABLE public.purchase_orders;

CREATE TABLE public.purchase_orders (
                                        purchase_order_id uuid DEFAULT gen_random_uuid() NOT NULL,
                                        order_number varchar(100) NOT NULL,
                                        supplier_id uuid NOT NULL,
                                        created_by uuid NOT NULL,
                                        order_date timestamp DEFAULT CURRENT_TIMESTAMP NULL,
                                        expected_date date NULL,
                                        status varchar(30) DEFAULT 'PENDING'::character varying NULL,
                                        total_amount numeric(12, 2) DEFAULT 0 NULL,
                                        created_at timestamp DEFAULT CURRENT_TIMESTAMP NULL,
                                        CONSTRAINT purchase_orders_order_number_key UNIQUE (order_number),
                                        CONSTRAINT purchase_orders_pkey PRIMARY KEY (purchase_order_id),
                                        CONSTRAINT fk_po_created_by FOREIGN KEY (created_by) REFERENCES public.users(user_id),
                                        CONSTRAINT fk_po_supplier FOREIGN KEY (supplier_id) REFERENCES public.suppliers(supplier_id)
);


-- public.sales definition

-- Drop table

-- DROP TABLE public.sales;

CREATE TABLE public.sales (
                              sale_id uuid DEFAULT gen_random_uuid() NOT NULL,
                              invoice_number varchar(100) NOT NULL,
                              cashier_id uuid NOT NULL,
                              sale_date timestamp DEFAULT CURRENT_TIMESTAMP NULL,
                              subtotal numeric(12, 2) DEFAULT 0 NULL,
                              discount numeric(12, 2) DEFAULT 0 NULL,
                              tax numeric(12, 2) DEFAULT 0 NULL,
                              total_amount numeric(12, 2) DEFAULT 0 NULL,
                              status varchar(30) DEFAULT 'COMPLETED'::character varying NULL,
                              CONSTRAINT sales_invoice_number_key UNIQUE (invoice_number),
                              CONSTRAINT sales_pkey PRIMARY KEY (sale_id),
                              CONSTRAINT fk_sale_cashier FOREIGN KEY (cashier_id) REFERENCES public.users(user_id)
);


-- public.stock_transactions definition

-- Drop table

-- DROP TABLE public.stock_transactions;

CREATE TABLE public.stock_transactions (
                                           transaction_id uuid DEFAULT gen_random_uuid() NOT NULL,
                                           medicine_id uuid NOT NULL,
                                           batch_id uuid NOT NULL,
                                           transaction_type varchar(50) NOT NULL,
                                           quantity int4 NOT NULL,
                                           reference_type varchar(50) NULL,
                                           reference_id uuid NULL,
                                           performed_by uuid NOT NULL,
                                           transaction_date timestamp DEFAULT CURRENT_TIMESTAMP NULL,
                                           remarks text NULL,
                                           CONSTRAINT stock_transactions_pkey PRIMARY KEY (transaction_id),
                                           CONSTRAINT fk_stock_batch FOREIGN KEY (batch_id) REFERENCES public.medicine_batches(batch_id),
                                           CONSTRAINT fk_stock_medicine FOREIGN KEY (medicine_id) REFERENCES public.medicines(medicine_id),
                                           CONSTRAINT fk_stock_user FOREIGN KEY (performed_by) REFERENCES public.users(user_id)
);


-- public.grn_items definition

-- Drop table

-- DROP TABLE public.grn_items;

CREATE TABLE public.grn_items (
                                  grn_item_id uuid DEFAULT gen_random_uuid() NOT NULL,
                                  grn_id uuid NOT NULL,
                                  medicine_id uuid NOT NULL,
                                  batch_id uuid NOT NULL,
                                  quantity int4 NOT NULL,
                                  unit_cost numeric(12, 2) NOT NULL,
                                  total_cost numeric(12, 2) NOT NULL,
                                  CONSTRAINT grn_items_pkey PRIMARY KEY (grn_item_id),
                                  CONSTRAINT fk_grn_item_batch FOREIGN KEY (batch_id) REFERENCES public.medicine_batches(batch_id),
                                  CONSTRAINT fk_grn_item_grn FOREIGN KEY (grn_id) REFERENCES public.grns(grn_id) ON DELETE CASCADE,
                                  CONSTRAINT fk_grn_item_medicine FOREIGN KEY (medicine_id) REFERENCES public.medicines(medicine_id)
);


-- public.payments definition

-- Drop table

-- DROP TABLE public.payments;

CREATE TABLE public.payments (
                                 payment_id uuid DEFAULT gen_random_uuid() NOT NULL,
                                 sale_id uuid NOT NULL,
                                 payment_method varchar(30) NOT NULL,
                                 amount numeric(12, 2) NOT NULL,
                                 payment_status varchar(30) DEFAULT 'COMPLETED'::character varying NULL,
                                 transaction_reference varchar(150) NULL,
                                 payment_date timestamp DEFAULT CURRENT_TIMESTAMP NULL,
                                 CONSTRAINT payments_pkey PRIMARY KEY (payment_id),
                                 CONSTRAINT fk_payment_sale FOREIGN KEY (sale_id) REFERENCES public.sales(sale_id)
);


-- public.purchase_order_items definition

-- Drop table

-- DROP TABLE public.purchase_order_items;

CREATE TABLE public.purchase_order_items (
                                             order_item_id uuid DEFAULT gen_random_uuid() NOT NULL,
                                             purchase_order_id uuid NOT NULL,
                                             medicine_id uuid NOT NULL,
                                             quantity int4 NOT NULL,
                                             unit_price numeric(12, 2) NOT NULL,
                                             total_price numeric(12, 2) NOT NULL,
                                             CONSTRAINT purchase_order_items_pkey PRIMARY KEY (order_item_id),
                                             CONSTRAINT fk_po_item_medicine FOREIGN KEY (medicine_id) REFERENCES public.medicines(medicine_id),
                                             CONSTRAINT fk_po_item_order FOREIGN KEY (purchase_order_id) REFERENCES public.purchase_orders(purchase_order_id) ON DELETE CASCADE
);


-- public.sale_items definition

-- Drop table

-- DROP TABLE public.sale_items;

CREATE TABLE public.sale_items (
                                   sale_item_id uuid DEFAULT gen_random_uuid() NOT NULL,
                                   sale_id uuid NOT NULL,
                                   medicine_id uuid NOT NULL,
                                   batch_id uuid NOT NULL,
                                   quantity int4 NOT NULL,
                                   unit_price numeric(12, 2) NOT NULL,
                                   unit_cost numeric(12, 2) NOT NULL,
                                   discount numeric(12, 2) DEFAULT 0 NULL,
                                   total_price numeric(12, 2) NOT NULL,
                                   line_group_id uuid NULL,
                                   CONSTRAINT sale_items_pkey PRIMARY KEY (sale_item_id),
                                   CONSTRAINT fk_sale_item_batch FOREIGN KEY (batch_id) REFERENCES public.medicine_batches(batch_id),
                                   CONSTRAINT fk_sale_item_medicine FOREIGN KEY (medicine_id) REFERENCES public.medicines(medicine_id),
                                   CONSTRAINT fk_sale_item_sale FOREIGN KEY (sale_id) REFERENCES public.sales(sale_id) ON DELETE CASCADE
);


-- public.sale_returns definition

-- Drop table

-- DROP TABLE public.sale_returns;

CREATE TABLE public.sale_returns (
                                     return_id uuid DEFAULT gen_random_uuid() NOT NULL,
                                     sale_item_id uuid NOT NULL,
                                     quantity int4 NOT NULL,
                                     reason varchar(255) NULL,
                                     returned_by uuid NOT NULL,
                                     return_date timestamp DEFAULT CURRENT_TIMESTAMP NOT NULL,
                                     CONSTRAINT chk_sale_return_quantity CHECK ((quantity > 0)),
                                     CONSTRAINT sale_returns_pkey PRIMARY KEY (return_id),
                                     CONSTRAINT fk_sale_return_item FOREIGN KEY (sale_item_id) REFERENCES public.sale_items(sale_item_id),
                                     CONSTRAINT fk_sale_return_user FOREIGN KEY (returned_by) REFERENCES public.users(user_id)
);