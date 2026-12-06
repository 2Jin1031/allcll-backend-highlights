ALTER TABLE `graduation_department_info`
  MODIFY COLUMN `dept_cd` varchar(255) NOT NULL,
  ADD CONSTRAINT `uk_graduation_department_info_year_dept_cd` UNIQUE (`admission_year`, `dept_cd`),
  ADD CONSTRAINT `uk_graduation_department_info_year_dept_nm` UNIQUE (`admission_year`, `dept_nm`);
