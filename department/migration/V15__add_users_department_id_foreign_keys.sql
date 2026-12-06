ALTER TABLE `users`
  ADD COLUMN `primary_dept_id` bigint DEFAULT NULL,
  ADD COLUMN `secondary_dept_id` bigint DEFAULT NULL,
  ADD CONSTRAINT `fk_users_primary_dept` FOREIGN KEY (`primary_dept_id`) REFERENCES `graduation_department_info` (`id`),
  ADD CONSTRAINT `fk_users_secondary_dept` FOREIGN KEY (`secondary_dept_id`) REFERENCES `graduation_department_info` (`id`);

UPDATE `users` u
  LEFT JOIN `graduation_department_info` primary_dept
    ON primary_dept.`admission_year` = u.`admission_year`
    AND primary_dept.`dept_cd` = u.`dept_cd`
  LEFT JOIN `graduation_department_info` secondary_dept
    ON secondary_dept.`admission_year` = u.`admission_year`
    AND secondary_dept.`dept_cd` = u.`double_dept_cd`
SET u.`primary_dept_id` = primary_dept.`id`,
    u.`secondary_dept_id` = secondary_dept.`id`;
