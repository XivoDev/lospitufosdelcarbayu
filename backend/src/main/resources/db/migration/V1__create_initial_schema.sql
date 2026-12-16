-- Cuentas de acceso: admins, socios y colaboradores
CREATE TABLE users (
                       id            BIGINT       NOT NULL AUTO_INCREMENT,
                       email         VARCHAR(255) NOT NULL,
                       password_hash VARCHAR(255) NOT NULL,
                       role          VARCHAR(20)  NOT NULL,
                       enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
                       created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                       PRIMARY KEY (id),
                       CONSTRAINT uq_users_email UNIQUE (email),
                       CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'MEMBER', 'PARTNER'))
);

-- Socios del club
CREATE TABLE members (
                         id            BIGINT       NOT NULL AUTO_INCREMENT,
                         user_id       BIGINT       NULL,
                         public_id     CHAR(36)     NOT NULL,
                         member_number VARCHAR(20)  NOT NULL,
                         first_name    VARCHAR(100) NOT NULL,
                         last_name     VARCHAR(150) NOT NULL,
                         phone         VARCHAR(30)  NULL,
                         birth_date    DATE         NULL,
                         status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
                         joined_at     DATE         NOT NULL,
                         PRIMARY KEY (id),
                         CONSTRAINT uq_members_user_id UNIQUE (user_id),
                         CONSTRAINT uq_members_public_id UNIQUE (public_id),
                         CONSTRAINT uq_members_member_number UNIQUE (member_number),
                         CONSTRAINT fk_members_user FOREIGN KEY (user_id) REFERENCES users (id),
                         CONSTRAINT chk_members_status CHECK (status IN ('ACTIVE', 'SUSPENDED', 'CANCELLED'))
);

-- Periodos de cuota: de aquí sale si un socio está al corriente
CREATE TABLE memberships (
                             id             BIGINT      NOT NULL AUTO_INCREMENT,
                             member_id      BIGINT      NOT NULL,
                             valid_from     DATE        NOT NULL,
                             valid_to       DATE        NOT NULL,
                             payment_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                             PRIMARY KEY (id),
                             CONSTRAINT fk_memberships_member FOREIGN KEY (member_id) REFERENCES members (id),
                             CONSTRAINT chk_memberships_dates CHECK (valid_to >= valid_from),
                             CONSTRAINT chk_memberships_payment CHECK (payment_status IN ('PAID', 'PENDING', 'EXPIRED'))
);
CREATE INDEX idx_memberships_member_valid_to ON memberships (member_id, valid_to);

-- Negocios colaboradores
CREATE TABLE partners (
                          id                  BIGINT       NOT NULL AUTO_INCREMENT,
                          user_id             BIGINT       NOT NULL,
                          business_name       VARCHAR(150) NOT NULL,
                          address             VARCHAR(255) NULL,
                          city                VARCHAR(100) NULL,
                          benefit_description VARCHAR(500) NULL,
                          active              BOOLEAN      NOT NULL DEFAULT TRUE,
                          PRIMARY KEY (id),
                          CONSTRAINT uq_partners_user_id UNIQUE (user_id),
                          CONSTRAINT fk_partners_user FOREIGN KEY (user_id) REFERENCES users (id)
);

-- Registro de cada comprobación de QR (incluidos los intentos fallidos)
CREATE TABLE verifications (
                               id          BIGINT      NOT NULL AUTO_INCREMENT,
                               partner_id  BIGINT      NOT NULL,
                               member_id   BIGINT      NULL,
                               result      VARCHAR(30) NOT NULL,
                               verified_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                               PRIMARY KEY (id),
                               CONSTRAINT fk_verifications_partner FOREIGN KEY (partner_id) REFERENCES partners (id),
                               CONSTRAINT fk_verifications_member FOREIGN KEY (member_id) REFERENCES members (id),
                               CONSTRAINT chk_verifications_result CHECK (result IN ('VALID', 'EXPIRED_MEMBERSHIP', 'SUSPENDED', 'INVALID_TOKEN'))
);
CREATE INDEX idx_verifications_partner_date ON verifications (partner_id, verified_at);
CREATE INDEX idx_verifications_member ON verifications (member_id);