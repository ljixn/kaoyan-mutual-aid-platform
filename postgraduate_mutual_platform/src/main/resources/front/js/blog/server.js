// 初始化时间
function initDate(oldDate, full) {
    if (!oldDate) {
        return '--';
    }

    var odate = new Date(oldDate);
    if (isNaN(odate.getTime())) {
        return '--';
    }

    var year = odate.getFullYear();
    var month = odate.getMonth() < 9 ? '0' + (odate.getMonth() + 1) : (odate.getMonth() + 1);
    var date = odate.getDate() < 10 ? '0' + odate.getDate() : odate.getDate();

    if (full == 'all') {
        var text = oldDate.toString();
        var t = text.split(' ')[0];
        var arr = t.split('-');
        if (arr.length === 3) {
            return arr[0] + '年' + arr[1] + '月' + arr[2] + '日';
        }
        return year + '年' + month + '月' + date + '日';
    } else if (full == 'year') {
        return year;
    } else if (full == 'month') {
        return odate.getMonth() + 1;
    } else if (full == 'date') {
        return date;
    } else if (full == 'newDate') {
        return year + '年' + month + '月' + date + '日';
    }
    return '--';
}
