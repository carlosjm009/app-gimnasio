import zipfile

zip_path = r"C:\Users\carlos\AppData\Local\Temp\gradle-8.5-bin.zip"
with zipfile.ZipFile(zip_path, 'r') as z:
    for n in z.namelist():
        if n.endswith('.jar') and 'wrapper' in n.lower():
            info = z.getinfo(n)
            print(f"{n} ({info.file_size} bytes)")