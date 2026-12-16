#!/usr/bin/env bash
# Dong bo toan bo thu muc DIA_CD_NOP_BAI tu ma nguon, jar, CSDL va bao cao chinh thuc o thu muc goc.
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

require_java
[ -f "$JAR_PATH" ] || build_jar
[ -f "$DB_PATH" ] || init_db

OUT="$PROJECT_DIR/DIA_CD_NOP_BAI"
mkdir -p "$OUT/1_BaoCao_Word" "$OUT/2_SourceCode" "$OUT/3_CSDL_SQL" "$OUT/4_PhanMem_ChayNgay_Desktop"

if [ -f "$PROJECT_DIR/BaoCao_KyNangNgheNghiep_QuanLyCuaHangGiayDep.docx" ]; then
    rm -f "$OUT/1_BaoCao_Word/"*.docx "$OUT/1_BaoCao_Word/"*.pdf
    cp -p "$PROJECT_DIR/BaoCao_KyNangNgheNghiep_QuanLyCuaHangGiayDep.docx" "$OUT/1_BaoCao_Word/"
    [ -f "$PROJECT_DIR/BaoCao_KyNangNgheNghiep_QuanLyCuaHangGiayDep.pdf" ] && \
        cp -p "$PROJECT_DIR/BaoCao_KyNangNgheNghiep_QuanLyCuaHangGiayDep.pdf" "$OUT/1_BaoCao_Word/"
fi

rm -rf "$OUT/2_SourceCode/"* "$OUT/2_SourceCode/.mvn"
cp -rp "$PROJECT_DIR/src" "$PROJECT_DIR/pom.xml" "$PROJECT_DIR/mvnw" "$PROJECT_DIR/mvnw.cmd" \
       "$PROJECT_DIR/.mvn" "$PROJECT_DIR/scripts" "$PROJECT_DIR/database" \
       "$PROJECT_DIR/setup.bat" "$PROJECT_DIR/run.bat" "$PROJECT_DIR/run.sh" "$PROJECT_DIR/README.md" \
       "$OUT/2_SourceCode/"
chmod +x "$OUT/2_SourceCode/mvnw" "$OUT/2_SourceCode/run.sh" "$OUT/2_SourceCode/scripts/"*.sh

rm -f "$OUT/3_CSDL_SQL/"*.sql "$OUT/3_CSDL_SQL/shoestore.db"*
cp -p "$PROJECT_DIR/database/schema_sqlite.sql" "$PROJECT_DIR/database/schema_mysql.sql" \
      "$PROJECT_DIR/database/schema_sqlserver.sql" "$DB_PATH" "$OUT/3_CSDL_SQL/"

rm -f "$OUT/4_PhanMem_ChayNgay_Desktop/shoestore-app.jar" "$OUT/4_PhanMem_ChayNgay_Desktop/shoestore.db"*
cp -p "$JAR_PATH" "$DB_PATH" "$OUT/4_PhanMem_ChayNgay_Desktop/"
chmod +x "$OUT/4_PhanMem_ChayNgay_Desktop/Chay_Phan_Mem_Linux.sh"

echo "[OK] Da dong bo thu muc DIA_CD_NOP_BAI"
