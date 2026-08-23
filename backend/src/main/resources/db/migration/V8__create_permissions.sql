CREATE TABLE permissions (
                             id UUID PRIMARY KEY,

                             code VARCHAR(150) NOT NULL,
                             name VARCHAR(150) NOT NULL,
                             description TEXT,
                             module VARCHAR(80) NOT NULL,

                             CONSTRAINT uq_permissions_code
                                 UNIQUE (code)
);