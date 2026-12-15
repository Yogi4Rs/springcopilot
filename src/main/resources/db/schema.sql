CREATE TABLE IF NOT EXISTS address (
    id           BIGSERIAL PRIMARY KEY,
    door_number  VARCHAR(20)  NOT NULL,
    place        VARCHAR(100) NOT NULL,
    city         VARCHAR(100) NOT NULL
);

-- "class" is a reserved word, hence "classroom"
CREATE TABLE IF NOT EXISTS classroom (
    id                BIGSERIAL PRIMARY KEY,
    name              VARCHAR(10) NOT NULL UNIQUE,
    grade             SMALLINT    NOT NULL,
    section           VARCHAR(5)  NOT NULL,
    room_number       VARCHAR(10),
    class_teacher_id  BIGINT UNIQUE,  -- homeroom teacher; a teacher can be in charge of at most one class
    UNIQUE (grade, section)
);

-- One-to-one: each teacher/student points to its own address (UNIQUE enforces one owner per address row)
CREATE TABLE IF NOT EXISTS teacher (
    id          BIGSERIAL PRIMARY KEY,
    first_name  VARCHAR(50)  NOT NULL,
    last_name   VARCHAR(50)  NOT NULL,
    department  VARCHAR(100) NOT NULL CHECK (department IN ('Mathematics', 'Science', 'English')),
    address_id  BIGINT UNIQUE REFERENCES address (id),
    UNIQUE (id, department)  -- target of subject_teacher's composite foreign key
);

CREATE TABLE IF NOT EXISTS student (
    id            BIGSERIAL PRIMARY KEY,
    first_name    VARCHAR(50) NOT NULL,
    last_name     VARCHAR(50) NOT NULL,
    classroom_id  BIGINT NOT NULL REFERENCES classroom (id),
    address_id    BIGINT UNIQUE REFERENCES address (id)
);

-- Subject teacher for each class: exactly one teacher per (classroom, department),
-- and the composite FK guarantees the teacher actually belongs to that department.
CREATE TABLE IF NOT EXISTS subject_teacher (
    classroom_id  BIGINT       NOT NULL REFERENCES classroom (id),
    department    VARCHAR(100) NOT NULL CHECK (department IN ('Mathematics', 'Science', 'English')),
    teacher_id    BIGINT       NOT NULL,
    PRIMARY KEY (classroom_id, department),
    FOREIGN KEY (teacher_id, department) REFERENCES teacher (id, department),
    UNIQUE (classroom_id, teacher_id)  -- target of classroom's class-teacher foreign key
);

-- The class teacher (homeroom) must be one of the subject teachers of that same class.
-- Added after subject_teacher exists because the two tables reference each other.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'classroom_class_teacher_fkey') THEN
        ALTER TABLE classroom
            ADD CONSTRAINT classroom_class_teacher_fkey
            FOREIGN KEY (id, class_teacher_id) REFERENCES subject_teacher (classroom_id, teacher_id);
    END IF;
END $$;
