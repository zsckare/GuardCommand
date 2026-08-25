ALTER TABLE locations
DROP CONSTRAINT chk_locations_geofence_radius;

ALTER TABLE locations
ALTER COLUMN geofence_radius
TYPE NUMERIC(8, 2)
USING geofence_radius::NUMERIC(8, 2);

ALTER TABLE locations
    ADD CONSTRAINT chk_locations_geofence_radius
        CHECK (
            (
                geofence_active = FALSE
                    AND geofence_radius IS NULL
                )
                OR
            (
                geofence_active = TRUE
                    AND geofence_radius IS NOT NULL
                    AND geofence_radius > 0
                )
            );