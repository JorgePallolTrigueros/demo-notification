-- Preparación manual para una base MySQL nueva, después de crear user y product.
-- Comprueba que email sea VARCHAR(255) con la misma intercalación e id sea BIGINT.
-- Este script no actualiza tablas históricas ni añade datos.
CREATE TABLE campaign (
    id_campaign BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description VARCHAR(255) NOT NULL,
    discount DECIMAL(38,2) NOT NULL,
    days_duration INT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    ended_at DATETIME(6),
    enabled BOOLEAN NOT NULL,
    CHECK (discount BETWEEN 0 AND 1),
    CHECK (days_duration BETWEEN 1 AND 365)
);

CREATE TABLE user_campaign (
    campaign_id BIGINT NOT NULL,
    user_id VARCHAR(255) NOT NULL,
    PRIMARY KEY (campaign_id, user_id),
    FOREIGN KEY (campaign_id) REFERENCES campaign(id_campaign),
    FOREIGN KEY (user_id) REFERENCES `user`(email)
);

CREATE TABLE product_campaign (
    campaign_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    PRIMARY KEY (campaign_id, product_id),
    FOREIGN KEY (campaign_id) REFERENCES campaign(id_campaign),
    FOREIGN KEY (product_id) REFERENCES product(id)
);
