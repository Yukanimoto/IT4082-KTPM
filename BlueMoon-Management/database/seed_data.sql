USE bluemoon_demo;
INSERT IGNORE INTO households(id,code) VALUES (1,'H-1201'),(2,'H-1202');
INSERT IGNORE INTO residents(id,full_name) VALUES (1,'Nguyễn Văn An'),(2,'Trần Thị Bình'),(3,'Nguyễn Minh Anh'),(4,'Lê Văn Nam');
INSERT IGNORE INTO household_members(household_id,resident_id,relation_to_head) VALUES (1,1,'CHU_HO'),(1,2,'VO_CHONG');
