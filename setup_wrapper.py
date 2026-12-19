import zipfile, os

zip_path = r"C:\Users\carlos\AppData\Local\Temp\gradle-8.5-bin.zip"
wrapper_dir = r"D:\carlos\programar\app_gimnasio\gradle\wrapper"

with zipfile.ZipFile(zip_path, 'r') as z:
    jar_data = z.read("gradle-8.5/lib/gradle-wrapper-shared-8.5.jar")
    with open(os.path.join(wrapper_dir, "gradle-wrapper.jar"), 'wb') as f:
        f.write(jar_data)
    print("gradle-wrapper.jar extraído (de gradle-wrapper-shared-8.5.jar)")

props = """distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\\://services.gradle.org/distributions/gradle-8.5-bin.zip
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
"""
with open(os.path.join(wrapper_dir, "gradle-wrapper.properties"), 'w') as f:
    f.write(props)
print("gradle-wrapper.properties creado")

print("Wrapper configurado en:", wrapper_dir)
print("Contenido:", os.listdir(wrapper_dir))