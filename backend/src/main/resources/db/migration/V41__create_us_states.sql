CREATE TABLE us_states (
                           id UUID PRIMARY KEY,

                           code VARCHAR(2) NOT NULL,
                           name VARCHAR(100) NOT NULL,

                           CONSTRAINT uq_us_states_code
                               UNIQUE (code),

                           CONSTRAINT uq_us_states_name
                               UNIQUE (name)
);

INSERT INTO us_states (
    id,
    code,
    name
)
VALUES
    (gen_random_uuid(), 'AL', 'Alabama'),
    (gen_random_uuid(), 'AK', 'Alaska'),
    (gen_random_uuid(), 'AZ', 'Arizona'),
    (gen_random_uuid(), 'AR', 'Arkansas'),
    (gen_random_uuid(), 'CA', 'California'),
    (gen_random_uuid(), 'CO', 'Colorado'),
    (gen_random_uuid(), 'CT', 'Connecticut'),
    (gen_random_uuid(), 'DE', 'Delaware'),
    (gen_random_uuid(), 'FL', 'Florida'),
    (gen_random_uuid(), 'GA', 'Georgia'),
    (gen_random_uuid(), 'HI', 'Hawaii'),
    (gen_random_uuid(), 'ID', 'Idaho'),
    (gen_random_uuid(), 'IL', 'Illinois'),
    (gen_random_uuid(), 'IN', 'Indiana'),
    (gen_random_uuid(), 'IA', 'Iowa'),
    (gen_random_uuid(), 'KS', 'Kansas'),
    (gen_random_uuid(), 'KY', 'Kentucky'),
    (gen_random_uuid(), 'LA', 'Louisiana'),
    (gen_random_uuid(), 'ME', 'Maine'),
    (gen_random_uuid(), 'MD', 'Maryland'),
    (gen_random_uuid(), 'MA', 'Massachusetts'),
    (gen_random_uuid(), 'MI', 'Michigan'),
    (gen_random_uuid(), 'MN', 'Minnesota'),
    (gen_random_uuid(), 'MS', 'Mississippi'),
    (gen_random_uuid(), 'MO', 'Missouri'),
    (gen_random_uuid(), 'MT', 'Montana'),
    (gen_random_uuid(), 'NE', 'Nebraska'),
    (gen_random_uuid(), 'NV', 'Nevada'),
    (gen_random_uuid(), 'NH', 'New Hampshire'),
    (gen_random_uuid(), 'NJ', 'New Jersey'),
    (gen_random_uuid(), 'NM', 'New Mexico'),
    (gen_random_uuid(), 'NY', 'New York'),
    (gen_random_uuid(), 'NC', 'North Carolina'),
    (gen_random_uuid(), 'ND', 'North Dakota'),
    (gen_random_uuid(), 'OH', 'Ohio'),
    (gen_random_uuid(), 'OK', 'Oklahoma'),
    (gen_random_uuid(), 'OR', 'Oregon'),
    (gen_random_uuid(), 'PA', 'Pennsylvania'),
    (gen_random_uuid(), 'RI', 'Rhode Island'),
    (gen_random_uuid(), 'SC', 'South Carolina'),
    (gen_random_uuid(), 'SD', 'South Dakota'),
    (gen_random_uuid(), 'TN', 'Tennessee'),
    (gen_random_uuid(), 'TX', 'Texas'),
    (gen_random_uuid(), 'UT', 'Utah'),
    (gen_random_uuid(), 'VT', 'Vermont'),
    (gen_random_uuid(), 'VA', 'Virginia'),
    (gen_random_uuid(), 'WA', 'Washington'),
    (gen_random_uuid(), 'WV', 'West Virginia'),
    (gen_random_uuid(), 'WI', 'Wisconsin'),
    (gen_random_uuid(), 'WY', 'Wyoming'),
    (gen_random_uuid(), 'DC', 'District of Columbia');