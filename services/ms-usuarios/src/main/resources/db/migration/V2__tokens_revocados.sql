-- HU-02: tokens cerrados con «Cerrar sesión»; se guardan solo hasta que vencen.
CREATE TABLE token_revocado (
    jti    VARCHAR(64) PRIMARY KEY,
    expira TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_token_revocado_expira ON token_revocado (expira);
