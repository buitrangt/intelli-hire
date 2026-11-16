-- Starter catalogue so the skill picker has suggestions on day one.
-- It is not the full list: a skill typed by a user that is not here is added automatically.
INSERT INTO skills (id, name, category, type, aliases, created_at, created_by, updated_at, updated_by)
SELECT gen_random_uuid()::text, v.name, v.category, v.type, v.aliases::jsonb, now(), 'system', now(), 'system'
FROM (VALUES
    -- Backend
    ('Java',              'Backend',  'TECHNICAL', '["java"]'),
    ('Spring Boot',       'Backend',  'TECHNICAL', '["spring", "springboot"]'),
    ('Python',            'Backend',  'TECHNICAL', '["py"]'),
    ('Node.js',           'Backend',  'TECHNICAL', '["node", "nodejs"]'),
    ('Go',                'Backend',  'TECHNICAL', '["golang"]'),
    ('PHP',               'Backend',  'TECHNICAL', '["laravel"]'),
    ('.NET',              'Backend',  'TECHNICAL', '["dotnet", "asp.net"]'),
    ('Kafka',             'Backend',  'TOOL',      '["apache kafka"]'),
    -- Frontend
    ('JavaScript',        'Frontend', 'TECHNICAL', '["js", "ecmascript"]'),
    ('TypeScript',        'Frontend', 'TECHNICAL', '["ts"]'),
    ('React',             'Frontend', 'TECHNICAL', '["reactjs", "react.js"]'),
    ('Vue.js',            'Frontend', 'TECHNICAL', '["vue", "vuejs"]'),
    ('Angular',           'Frontend', 'TECHNICAL', '["angularjs"]'),
    ('HTML/CSS',          'Frontend', 'TECHNICAL', '["html", "css"]'),
    -- Mobile
    ('Kotlin',            'Mobile',   'TECHNICAL', '["kotlin"]'),
    ('Swift',             'Mobile',   'TECHNICAL', '["swiftui"]'),
    ('Flutter',           'Mobile',   'TECHNICAL', '["dart"]'),
    ('React Native',      'Mobile',   'TECHNICAL', '["rn"]'),
    ('Android',           'Mobile',   'TECHNICAL', '["android sdk"]'),
    ('iOS',               'Mobile',   'TECHNICAL', '["ios sdk"]'),
    -- Game
    ('Unity',             'Game',     'TECHNICAL', '["unity3d"]'),
    ('Unreal Engine',     'Game',     'TECHNICAL', '["unreal", "ue4", "ue5"]'),
    ('Godot',             'Game',     'TECHNICAL', '["godot engine"]'),
    ('Cocos Creator',     'Game',     'TECHNICAL', '["cocos", "cocos2d"]'),
    ('C#',                'Game',     'TECHNICAL', '["csharp"]'),
    ('C++',               'Game',     'TECHNICAL', '["cpp"]'),
    ('Shader Programming','Game',     'TECHNICAL', '["hlsl", "glsl", "shader"]'),
    -- Database
    ('SQL',               'Database', 'TECHNICAL', '["sql"]'),
    ('PostgreSQL',        'Database', 'TECHNICAL', '["postgres", "psql"]'),
    ('MySQL',             'Database', 'TECHNICAL', '["mariadb"]'),
    ('MongoDB',           'Database', 'TECHNICAL', '["mongo"]'),
    ('Redis',             'Database', 'TOOL',      '["redis"]'),
    -- Data / AI
    ('Machine Learning',  'Data/AI',  'TECHNICAL', '["ml"]'),
    ('Deep Learning',     'Data/AI',  'TECHNICAL', '["dl", "pytorch", "tensorflow"]'),
    ('Data Analysis',     'Data/AI',  'TECHNICAL', '["pandas", "phân tích dữ liệu"]'),
    ('Power BI',          'Data/AI',  'TOOL',      '["powerbi"]'),
    -- DevOps / Cloud
    ('Docker',            'DevOps',   'TOOL',      '["docker"]'),
    ('Kubernetes',        'DevOps',   'TOOL',      '["k8s"]'),
    ('AWS',               'DevOps',   'TOOL',      '["amazon web services"]'),
    ('Linux',             'DevOps',   'TOOL',      '["ubuntu", "bash"]'),
    ('CI/CD',             'DevOps',   'TOOL',      '["jenkins", "github actions"]'),
    ('Git',               'DevOps',   'TOOL',      '["github", "gitlab"]'),
    -- QA
    ('Manual Testing',    'QA',       'TECHNICAL', '["kiểm thử thủ công"]'),
    ('Automation Testing','QA',       'TECHNICAL', '["selenium", "playwright"]'),
    -- Design
    ('Figma',             'Design',   'TOOL',      '["figma"]'),
    ('UI/UX Design',      'Design',   'TECHNICAL', '["ui", "ux"]'),
    ('Photoshop',         'Design',   'TOOL',      '["ps"]'),
    ('2D/3D Art',         'Design',   'TECHNICAL', '["blender", "spine", "3ds max"]'),
    -- Product / Management
    ('Agile/Scrum',       'Management','TOOL',     '["scrum", "agile"]'),
    ('Jira',              'Management','TOOL',     '["jira"]'),
    -- Soft skills
    ('Communication',     'Soft',     'SOFT',      '["giao tiếp"]'),
    ('Teamwork',          'Soft',     'SOFT',      '["làm việc nhóm"]'),
    ('Problem Solving',   'Soft',     'SOFT',      '["giải quyết vấn đề"]'),
    ('English',           'Soft',     'SOFT',      '["tiếng anh"]'),
    ('Leadership',        'Soft',     'SOFT',      '["lãnh đạo"]')
) AS v(name, category, type, aliases);
