-- Manual migration (NO aplicada automáticamente).
-- Proyecto usa spring.jpa.hibernate.ddl-auto=update, pero se deja este SQL
-- como referencia explícita para crear la relación ejercicio-producto real.
--
-- Relación normalizada: un ejercicio puede recomendar N productos reales del catálogo,
-- y un producto puede recomendarse en N ejercicios.

CREATE TABLE IF NOT EXISTS anatomy_exercise_products (
    id BIGINT NOT NULL AUTO_INCREMENT,
    exercise_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_aep_exercise_product UNIQUE (exercise_id, product_id),
    CONSTRAINT fk_aep_exercise FOREIGN KEY (exercise_id) REFERENCES anatomy_exercises(id) ON DELETE CASCADE,
    CONSTRAINT fk_aep_product  FOREIGN KEY (product_id)  REFERENCES products(id) ON DELETE RESTRICT,
    INDEX idx_aep_exercise (exercise_id, display_order),
    INDEX idx_aep_product (product_id)
);